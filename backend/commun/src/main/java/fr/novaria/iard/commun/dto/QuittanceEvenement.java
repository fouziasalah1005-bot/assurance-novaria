package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record QuittanceEvenement(
        UUID quittanceId, String numero, UUID contratId, String numeroContrat, String assureId, String nomAssure,
        BigDecimal montant, LocalDate dateEcheance, String statut, LocalDate dateTraitement) {
}
