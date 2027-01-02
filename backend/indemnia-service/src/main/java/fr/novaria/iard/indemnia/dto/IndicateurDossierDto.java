package fr.novaria.iard.indemnia.dto;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.math.BigDecimal;

public record IndicateurDossierDto(StatutDossier statut, long nombre, BigDecimal indemnites) {
}
