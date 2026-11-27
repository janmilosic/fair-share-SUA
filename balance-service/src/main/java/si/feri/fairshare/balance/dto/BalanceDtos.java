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

    public record BalanceResponse(String groupId, List<MemberBalance> balances) {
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
