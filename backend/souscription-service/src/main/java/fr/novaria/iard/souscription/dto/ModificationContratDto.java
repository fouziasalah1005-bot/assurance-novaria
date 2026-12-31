package fr.novaria.iard.souscription.dto;

import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.TypeLogement;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Ce qu'un avenant peut changer. Un champ absent garde sa valeur actuelle.
 * Le bonus-malus, les sinistres et le conducteur n'y figurent pas : l'assuré ne peut pas les corriger pour payer moins.
 */
public record ModificationContratDto(
        @NotNull Formule formule,
        @Pattern(regexp = "\\d{5}", message = "Le code postal comporte 5 chiffres") String codePostal,
        @Size(max = 80) @Pattern(regexp = ".*\\S.*", message = "Indiquez le véhicule") String vehicule,
        @Min(1) @Max(60) Integer puissanceFiscale,
        @DecimalMin("500") @DecimalMax("150000") BigDecimal valeur,
        TypeLogement typeLogement,
        @Min(value = 9, message = "La surface minimale est 9 m²") @Max(1000) Integer surface,
        @DecimalMin("1000") @DecimalMax("200000") BigDecimal capitalMobilier) {
}
