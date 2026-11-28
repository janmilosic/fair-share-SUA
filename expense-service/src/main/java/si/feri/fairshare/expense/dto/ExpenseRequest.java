package si.feri.fairshare.expense.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import si.feri.fairshare.expense.model.SplitType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Podatki za nov ali spremenjen strošek. */
public record ExpenseRequest(

        @Schema(example = "1")
        @NotBlank String groupId,

        @Schema(description = "ID uporabnika, ki je plačal", example = "1")
        @NotBlank String paidBy,

        @Schema(example = "30.00")
        @NotNull @Positive BigDecimal amount,

        @Schema(example = "Nakup v Mercatorju")
        @NotBlank String description,

        @Schema(description = "ID kategorije (neobvezno)", example = "1")
        Long categoryId,

        @Schema(description = "EQUAL (privzeto) ali CUSTOM", example = "EQUAL")
        SplitType splitType,

        @Schema(description = "Pri EQUAL: med koga se deli. Če manjka, se vzamejo vsi člani skupine iz Group Service.",
                example = "[\"1\", \"2\", \"3\"]")
        List<String> participants,

        @Schema(description = "Pri CUSTOM: znesek za vsakega člana, npr. {\"1\": 20.00, \"2\": 10.00}")
        Map<String, BigDecimal> shares
) {
}
