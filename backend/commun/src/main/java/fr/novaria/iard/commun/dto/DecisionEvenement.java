package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Étape franchie dans Indemnia, l'application de gestion des sinistres. Novaria met à jour le dossier de l'assuré. */
public record DecisionEvenement(
        UUID sinistreId, String numero, String statut, String gestionnaire, String commentaire,
        BigDecimal montantExpertise, Integer vetuste, BigDecimal montantIndemnise) {
}
