package fr.novaria.iard.contrat.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AvenantDto(
        String numero, LocalDate dateEffet, Instant creeLe, String ancienneFormule, String nouvelleFormule,
        String ancienObjet, String nouvelObjet, BigDecimal anciennePrime, BigDecimal nouvellePrime,
        BigDecimal ancienneEcheance, BigDecimal nouvelleEcheance) {
}
