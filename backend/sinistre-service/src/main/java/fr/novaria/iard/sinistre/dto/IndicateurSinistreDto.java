package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import java.math.BigDecimal;

public record IndicateurSinistreDto(StatutSinistre statut, long nombre, BigDecimal indemnites) {
}
