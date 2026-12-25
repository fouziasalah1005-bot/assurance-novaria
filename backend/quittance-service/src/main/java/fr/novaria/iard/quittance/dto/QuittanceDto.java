package fr.novaria.iard.quittance.dto;

import fr.novaria.iard.quittance.enums.StatutQuittance;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record QuittanceDto(
        UUID id, String numero, UUID contratId, String numeroContrat, String nomAssure, LocalDate periodeDebut,
        LocalDate periodeFin, LocalDate dateEcheance, BigDecimal montant, StatutQuittance statut,
        LocalDate miseEnDemeureLe, LocalDate suspendueLe, LocalDate payeeLe) {
}
