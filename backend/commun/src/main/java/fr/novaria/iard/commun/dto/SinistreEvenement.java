package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** « declaration » accompagne seulement SINISTRE_DECLARE : tout ce qu'il faut à Indemnia pour ouvrir le dossier. */
public record SinistreEvenement(
        UUID sinistreId, String numero, String numeroContrat, String assureId, String nomAssure, String type,
        String statut, boolean garantieAcquise, BigDecimal montantIndemnise, String commentaire,
        DeclarationSinistre declaration) {
}
