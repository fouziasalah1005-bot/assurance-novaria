package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record DemandeAvancementDto(
        @NotNull StatutSinistre statut,
        @Size(max = 1000) String commentaire,
        @DecimalMin("0") @DecimalMax("1000000") BigDecimal montantExpertise,
        @Min(0) @Max(100) Integer vetuste) {
}
