package si.feri.fairshare.balance.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.feri.fairshare.balance.client.ExpenseClient;
import si.feri.fairshare.balance.client.GroupClient;
import si.feri.fairshare.balance.dto.BalanceDtos.BalanceResponse;
import si.feri.fairshare.balance.dto.BalanceDtos.ExpenseDto;
import si.feri.fairshare.balance.dto.BalanceDtos.GroupBalance;
import si.feri.fairshare.balance.dto.BalanceDtos.MemberBalance;
import si.feri.fairshare.balance.dto.BalanceDtos.ShareDto;
import si.feri.fairshare.balance.dto.BalanceDtos.Transfer;
import si.feri.fairshare.balance.dto.BalanceDtos.UserBalanceResponse;
import si.feri.fairshare.balance.model.Settlement;
import si.feri.fairshare.balance.repository.SettlementRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Izračun dolgov iz stroškov (Expense Service) in poravnav (lastna baza). */
@Service
public class BalanceService {

    private final ExpenseClient expenseClient;
    private final GroupClient groupClient;
    private final SettlementRepository settlementRepository;

    public BalanceService(ExpenseClient expenseClient, GroupClient groupClient,
                          SettlementRepository settlementRepository) {
        this.expenseClient = expenseClient;
        this.groupClient = groupClient;
        this.settlementRepository = settlementRepository;
    }

    /** Kdo komu koliko dolguje: neto stanje vsakega člana + predlagana nakazila. */
    @Transactional(readOnly = true)
    public BalanceResponse getBalances(String groupId) {
        Map<String, BigDecimal> balances = calculate(groupId);
        // člani skupine iz Group Service: pokažemo tudi tiste, ki še nimajo stroškov (stanje 0)
        groupClient.getMembers(groupId)
                .ifPresent(members -> members.forEach(m -> balances.putIfAbsent(m, BigDecimal.ZERO)));
        List<MemberBalance> list = balances.entrySet().stream()
                .map(e -> new MemberBalance(e.getKey(), e.getValue()))
                .toList();
        return new BalanceResponse(groupId, list, simplify(balances));
    }

    /**
     * Skupno stanje uporabnika v vseh skupinah.
     * Skupine dobimo iz Expense Service (kjer ima stroške) in iz lastnih poravnav.
     */
    @Transactional(readOnly = true)
    public UserBalanceResponse getUserBalance(String userId) {
        Set<String> groupIds = new TreeSet<>(expenseClient.getGroupIdsOfUser(userId));
        groupIds.addAll(settlementRepository.findGroupIdsByUser(userId));

        List<GroupBalance> groups = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        boolean hasDebts = false;
        for (String groupId : groupIds) {
            BigDecimal balance = calculate(groupId).getOrDefault(userId, BigDecimal.ZERO);
            groups.add(new GroupBalance(groupId, balance));
            total = total.add(balance);
            if (balance.signum() < 0) {
                hasDebts = true;
            }
        }
        return new UserBalanceResponse(userId, total, hasDebts, groups);
    }

    /** Najmanjši (približno) seznam nakazil, s katerimi se vsi dolgovi poravnajo. */
    @Transactional(readOnly = true)
    public List<Transfer> getSimplified(String groupId) {
        return simplify(calculate(groupId));
    }

    /**
     * Neto stanje = koliko je član plačal - koliko je njegov delež
     * + poravnave, ki jih je plačal - poravnave, ki jih je prejel.
     * Pozitivno: drugi mu dolgujejo. Negativno: on dolguje.
     */
    public Map<String, BigDecimal> calculate(String groupId) {
        Map<String, BigDecimal> balances = new TreeMap<>();

        for (ExpenseDto expense : expenseClient.getExpenses(groupId)) {
            add(balances, expense.paidBy(), expense.amount());
            if (expense.shares() != null) {
                for (ShareDto share : expense.shares()) {
                    if (share.amount() != null) {
                        add(balances, share.userId(), share.amount().negate());
                    }
                }
            }
        }

        for (Settlement s : settlementRepository.findByGroupIdOrderByCreatedAtDesc(groupId)) {
            add(balances, s.getFromUser(), s.getAmount());          // dolžnik je vrnil -> manj dolguje
            add(balances, s.getToUser(), s.getAmount().negate());   // upnik je prejel -> manj mu dolgujejo
        }
        return balances;
    }

    private void add(Map<String, BigDecimal> balances, String userId, BigDecimal value) {
        if (userId == null || value == null) {
            return;
        }
        balances.merge(userId, value, BigDecimal::add);
    }

    /**
     * Poenostavitev dolgov (pohlepni algoritem):
     * največji dolžnik plača največjemu upniku, dokler niso vsi na 0.
     * Primer: A dolguje B 10 €, B dolguje C 10 € -> A plača C 10 € (1 nakazilo namesto 2).
     */
    public List<Transfer> simplify(Map<String, BigDecimal> balances) {
        List<Map.Entry<String, BigDecimal>> creditors = new ArrayList<>();
        List<Map.Entry<String, BigDecimal>> debtors = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : balances.entrySet()) {
            if (e.getValue().signum() > 0) {
                creditors.add(Map.entry(e.getKey(), e.getValue()));
            } else if (e.getValue().signum() < 0) {
                debtors.add(Map.entry(e.getKey(), e.getValue().negate()));
            }
        }
        Comparator<Map.Entry<String, BigDecimal>> byAmountDesc =
                Map.Entry.<String, BigDecimal>comparingByValue().reversed();
        creditors.sort(byAmountDesc);
        debtors.sort(byAmountDesc);

        BigDecimal[] credit = creditors.stream().map(Map.Entry::getValue).toArray(BigDecimal[]::new);
        BigDecimal[] debt = debtors.stream().map(Map.Entry::getValue).toArray(BigDecimal[]::new);

        List<Transfer> transfers = new ArrayList<>();
        int c = 0;
        int d = 0;
        while (c < credit.length && d < debt.length) {
            BigDecimal pay = credit[c].min(debt[d]);
            if (pay.signum() > 0) {
                transfers.add(new Transfer(debtors.get(d).getKey(), creditors.get(c).getKey(), pay));
            }
            credit[c] = credit[c].subtract(pay);
            debt[d] = debt[d].subtract(pay);
            if (credit[c].signum() == 0) {
                c++;
            }
            if (debt[d].signum() == 0) {
                d++;
            }
        }
        return transfers;
    }
}
