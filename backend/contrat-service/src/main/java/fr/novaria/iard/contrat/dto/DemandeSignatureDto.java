package fr.novaria.iard.contrat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record DemandeSignatureDto(
        @NotNull @Pattern(regexp = "\\d{6}", message = "Le code comporte 6 chiffres") String code) {
}
