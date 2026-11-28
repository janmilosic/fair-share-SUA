package si.feri.fairshare.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Novo ime kategorije. */
public record CategoryUpdateRequest(
        @Schema(example = "Hrana in pijača") @NotBlank String name
) {
}
