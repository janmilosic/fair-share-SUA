package si.feri.fairshare.balance.dto;

import java.math.BigDecimal;
import java.util.List;

/** Podatkovni razredi za odgovore in za branje stroškov iz Expense Service. */
public final class BalanceDtos {

    private BalanceDtos() {
    }

    /** Neto stanje člana: pozitivno = drugi mu dolgujejo, negativno = on dolguje. */
    public record MemberBalance(String userId, BigDecimal balance) {
    }

    /** Stanje skupine: neto stanje članov + kdo komu koliko plača. */
    public record BalanceResponse(String groupId, List<MemberBalance> balances, List<Transfer> transfers) {
    }

    /** Stanje uporabnika v eni skupini. */
    public record GroupBalance(String groupId, BigDecimal balance) {
    }

    /** Skupno stanje uporabnika čez vse skupine (kliče ga User Service pred izbrisom računa). */
    public record UserBalanceResponse(String userId, BigDecimal total, boolean hasDebts, List<GroupBalance> groups) {
    }

    /** Eno nakazilo v poenostavljenem načrtu: fromUser plača toUser znesek amount. */
    public record Transfer(String fromUser, String toUser, BigDecimal amount) {
    }

    /** Strošek, kot ga vrne Expense Service (ostala polja se ignorirajo). */
    public record ExpenseDto(Long id, String paidBy, BigDecimal amount, List<ShareDto> shares) {
    }

    public record ShareDto(String userId, BigDecimal amount) {
    }
}
