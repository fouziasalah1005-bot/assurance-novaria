package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.TypeSinistre;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DemandeDeclarationDto(
        @NotNull UUID contratId,
        @NotNull TypeSinistre type,
        @NotNull LocalDate dateSurvenance,
        @NotBlank @Size(max = 150) String lieu,
        @NotBlank @Size(min = 20, max = 2000, message = "Décrivez les faits en 20 à 2 000 caractères")
        String description,
        @NotNull @DecimalMin("0") @DecimalMax("1000000") BigDecimal montantEstime) {
}
