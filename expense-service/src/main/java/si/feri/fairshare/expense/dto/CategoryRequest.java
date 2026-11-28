package si.feri.fairshare.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Podatki za novo kategorijo. */
public record CategoryRequest(
        @Schema(example = "1") @NotBlank String groupId,
        @Schema(example = "Hrana") @NotBlank String name
) {
}
