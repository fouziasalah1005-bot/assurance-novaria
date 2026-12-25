package fr.novaria.iard.souscription.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RisqueAutoDto(
        @NotBlank @Size(max = 80) String vehicule,
        @NotNull @Min(1) @Max(60) Integer puissanceFiscale,
        @NotNull @DecimalMin("500") @DecimalMax("150000") BigDecimal valeur,
        @NotNull @Pattern(regexp = "\\d{5}", message = "Le code postal comporte 5 chiffres") String codePostal,
        @NotNull @Past LocalDate dateNaissance,
        @NotNull @PastOrPresent LocalDate datePermis,
        @NotNull @DecimalMin(value = "0.50", message = "Le bonus maximal est 0,50")
        @DecimalMax(value = "3.50", message = "Le malus maximal est 3,50") BigDecimal bonusMalus,
        @NotNull @Min(0) @Max(20) Integer sinistresResponsables,
        boolean resiliePourNonPaiement) {
}
