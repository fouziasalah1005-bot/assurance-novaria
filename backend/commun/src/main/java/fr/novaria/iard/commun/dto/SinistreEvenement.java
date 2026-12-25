package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SinistreEvenement(
        UUID sinistreId, String numero, String numeroContrat, String assureId, String nomAssure, String type,
        String statut, boolean garantieAcquise, BigDecimal montantIndemnise, String commentaire) {
}
