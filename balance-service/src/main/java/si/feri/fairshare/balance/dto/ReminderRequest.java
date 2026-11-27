package si.feri.fairshare.balance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Podatki za nov opomnik. */
public record ReminderRequest(
        @Schema(example = "1") @NotBlank String groupId,
        @Schema(description = "Kdo pošlje opomnik (upnik)", example = "1") @NotBlank String fromUser,
        @Schema(description = "Komu je namenjen (dolžnik)", example = "2") @NotBlank String toUser,
        @Schema(description = "Neobvezno sporočilo", example = "Prosim, vrni denar za nakup.") String message
) {
}
