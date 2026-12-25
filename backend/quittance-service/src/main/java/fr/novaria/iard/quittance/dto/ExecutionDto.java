package fr.novaria.iard.quittance.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ExecutionDto(
        long id, String traitement, String parametre, String statut, Instant debut, Instant fin, long lus, long ecrits,
        long creees, long sansEcheance, long anomalies, BigDecimal montant, long nouveauxEssais, boolean reprise,
        boolean reprenable, String cause) {
}
