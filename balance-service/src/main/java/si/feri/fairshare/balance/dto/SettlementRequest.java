package si.feri.fairshare.balance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Podatki za novo ali spremenjeno poravnavo. */
public record SettlementRequest(
        @Schema(example = "1") @NotBlank String groupId,
        @Schema(description = "Kdo je plačal (dolžnik)", example = "2") @NotBlank String fromUser,
        @Schema(description = "Kdo je prejel denar", example = "1") @NotBlank String toUser,
        @Schema(example = "10.00") @NotNull @Positive BigDecimal amount
) {
}
