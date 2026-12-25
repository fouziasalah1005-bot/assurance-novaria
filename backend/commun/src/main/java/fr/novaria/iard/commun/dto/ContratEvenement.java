package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** État complet du contrat transporté par l'évènement : les consommateurs n'ont pas à rappeler contrat-service. */
public record ContratEvenement(
        UUID contratId, String numero, String assureId, String nomAssure, String produit, String formule,
        String objetAssure, Set<String> garanties, BigDecimal franchise, String fractionnement,
        BigDecimal montantEcheance, LocalDate dateEffet, LocalDate dateFin, LocalDate suspenduDepuis,
        String statut, String motif) {
}
