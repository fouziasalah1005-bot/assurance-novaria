package fr.novaria.iard.souscription.dto;

import fr.novaria.iard.souscription.enums.Occupation;
import fr.novaria.iard.souscription.enums.TypeLogement;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record RisqueHabitationDto(
        @NotNull TypeLogement typeLogement,
        @NotNull Occupation occupation,
        @NotNull @Min(value = 9, message = "La surface minimale est 9 m²") @Max(1000) Integer surface,
        @NotNull @Pattern(regexp = "\\d{5}", message = "Le code postal comporte 5 chiffres") String codePostal,
        @NotNull @DecimalMin("1000") @DecimalMax("200000") BigDecimal capitalMobilier,
        boolean alarme,
        @NotNull @Min(0) @Max(20) Integer sinistres,
        boolean resiliePourNonPaiement) {
}
