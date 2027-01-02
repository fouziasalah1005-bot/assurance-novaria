package fr.novaria.iard.indemnia.dto;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DossierResumeDto(
        UUID id, String numero, String numeroContrat, String nomAssure, String type, LocalDate dateSurvenance,
        LocalDate declareLe, BigDecimal montantEstime, BigDecimal montantIndemnise, StatutDossier statut,
        boolean garantieAcquise, boolean horsDelai) {
}
