package fr.novaria.iard.contrat.dto;

import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record ContratDto(
        UUID id, String numero, String assureId, String nomAssure, Produit produit, String formule,
        String libelleFormule, Fractionnement fractionnement, String objetAssure, Set<String> garanties,
        BigDecimal primeTtc, BigDecimal montantEcheance, BigDecimal franchise, String ibanFin,
        LocalDate dateEffet, LocalDate dateFin, LocalDate suspenduDepuis, StatutContrat statut,
        MotifFin motifFin, Instant signeLe, String empreinteSignature, LocalDate finRenonciation,
        boolean renonciationPossible, boolean resiliationPossible, LocalDate resiliablePartirDu,
        boolean signatureYousign, boolean documentSigne, boolean modificationPossible) {
}
