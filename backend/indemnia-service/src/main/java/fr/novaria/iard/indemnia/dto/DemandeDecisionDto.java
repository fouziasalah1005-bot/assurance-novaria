package fr.novaria.iard.indemnia.dto;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record DemandeDecisionDto(
        @NotNull StatutDossier statut,
        @Size(max = 1000) String commentaire,
        @DecimalMin("0") @DecimalMax("1000000") BigDecimal montantExpertise,
        @Min(0) @Max(100) Integer vetuste) {
}
