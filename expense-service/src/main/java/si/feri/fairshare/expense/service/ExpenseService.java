package si.feri.fairshare.expense.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import si.feri.fairshare.expense.client.GroupClient;
import si.feri.fairshare.expense.dto.ExpenseRequest;
import si.feri.fairshare.expense.exception.ApiException;
import si.feri.fairshare.expense.model.Category;
import si.feri.fairshare.expense.model.Expense;
import si.feri.fairshare.expense.model.ExpenseShare;
import si.feri.fairshare.expense.model.SplitType;
import si.feri.fairshare.expense.repository.CategoryRepository;
import si.feri.fairshare.expense.repository.ExpenseRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Poslovna logika za stroške. */
@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final GroupClient groupClient;

    public ExpenseService(ExpenseRepository expenseRepository,
                          CategoryRepository categoryRepository,
                          GroupClient groupClient) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.groupClient = groupClient;
    }

    @Transactional(readOnly = true)
    public List<Expense> findByGroup(String groupId) {
        return expenseRepository.findByGroupIdOrderByCreatedAtDesc(groupId);
    }

    @Transactional(readOnly = true)
    public List<String> findGroupIdsByUser(String userId) {
        return expenseRepository.findGroupIdsByUser(userId);
    }

    @Transactional(readOnly = true)
    public Expense findById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Strošek " + id + " ne obstaja"));
    }

    @Transactional
    public Expense create(ExpenseRequest request) {
        Expense expense = new Expense();
        expense.setCreatedAt(Instant.now());
        apply(expense, request);
        return expenseRepository.save(expense);
    }

    @Transactional
    public Expense update(Long id, ExpenseRequest request) {
        Expense expense = findById(id);
        if (!expense.getGroupId().equals(request.groupId())) {
            throw ApiException.badRequest("Skupine stroška ni mogoče spremeniti");
        }
        apply(expense, request);
        return expense; // spremembe se shranijo ob koncu transakcije
    }

    @Transactional
    public void delete(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw ApiException.notFound("Strošek " + id + " ne obstaja");
        }
        expenseRepository.deleteById(id);
    }

    /** Preveri podatke, izračuna deleže in jih prepiše v entiteto. */
    private void apply(Expense expense, ExpenseRequest request) {
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);

        if (request.categoryId() != null) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> ApiException.notFound("Kategorija " + request.categoryId() + " ne obstaja"));
            if (!category.getGroupId().equals(request.groupId())) {
                throw ApiException.badRequest("Kategorija ne pripada tej skupini");
            }
        }

        // Klic Group Service (če je vklopljen): dobimo člane skupine
        Optional<List<String>> members = groupClient.getMembers(request.groupId());
        if (members.isPresent() && !members.get().contains(request.paidBy())) {
            throw ApiException.badRequest("Plačnik " + request.paidBy() + " ni član skupine");
        }

        SplitType splitType = request.splitType() == null ? SplitType.EQUAL : request.splitType();
        List<ExpenseShare> shares = splitType == SplitType.EQUAL
                ? equalShares(amount, participants(request, members))
                : customShares(amount, request.shares());

        if (members.isPresent()) {
            for (ExpenseShare share : shares) {
                if (!members.get().contains(share.getUserId())) {
                    throw ApiException.badRequest("Uporabnik " + share.getUserId() + " ni član skupine");
                }
            }
        }

        expense.setGroupId(request.groupId());
        expense.setPaidBy(request.paidBy());
        expense.setAmount(amount);
        expense.setDescription(request.description());
        expense.setCategoryId(request.categoryId());
        expense.setSplitType(splitType);
        expense.getShares().clear();
        expense.getShares().addAll(shares);
    }

    private List<String> participants(ExpenseRequest request, Optional<List<String>> members) {
        if (request.participants() != null && !request.participants().isEmpty()) {
            return request.participants().stream().distinct().toList();
        }
        if (members.isPresent() && !members.get().isEmpty()) {
            return members.get();
        }
        throw ApiException.badRequest("Podaj seznam 'participants' (med koga se strošek deli)");
    }

    /**
     * Enakomerna delitev na cente natančno. Ostanek centov dobijo prvi udeleženci,
     * da se vsota vedno ujema z zneskom (npr. 10,00 € / 3 = 3,34 + 3,33 + 3,33).
     */
    private List<ExpenseShare> equalShares(BigDecimal amount, List<String> participants) {
        long totalCents = amount.movePointRight(2).longValueExact();
        int n = participants.size();
        long base = totalCents / n;
        long remainder = totalCents % n;

        List<ExpenseShare> shares = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            long cents = base + (i < remainder ? 1 : 0);
            shares.add(new ExpenseShare(participants.get(i), BigDecimal.valueOf(cents, 2)));
        }
        return shares;
    }

    /** Delitev po poljubnih zneskih; vsota se mora ujemati s celotnim zneskom. */
    private List<ExpenseShare> customShares(BigDecimal amount, Map<String, BigDecimal> requested) {
        if (requested == null || requested.isEmpty()) {
            throw ApiException.badRequest("Pri splitType CUSTOM podaj 'shares'");
        }
        List<ExpenseShare> shares = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> entry : requested.entrySet()) {
            if (entry.getValue() == null || entry.getValue().signum() <= 0) {
                throw ApiException.badRequest("Delež za " + entry.getKey() + " mora biti večji od 0");
            }
            BigDecimal value = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            sum = sum.add(value);
            shares.add(new ExpenseShare(entry.getKey(), value));
        }
        if (sum.compareTo(amount) != 0) {
            throw ApiException.badRequest("Vsota deležev (" + sum + ") se ne ujema z zneskom (" + amount + ")");
        }
        return shares;
    }
}
