package fr.novaria.iard.quittance.dto;

import fr.novaria.iard.quittance.enums.StatutQuittance;
import java.math.BigDecimal;

public record IndicateurQuittanceDto(StatutQuittance statut, long nombre, BigDecimal montant) {
}
