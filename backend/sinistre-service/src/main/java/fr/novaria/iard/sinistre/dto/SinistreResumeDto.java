package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SinistreResumeDto(
        UUID id, String numero, String numeroContrat, String nomAssure, String type, LocalDate dateSurvenance,
        LocalDate declareLe, BigDecimal montantEstime, BigDecimal montantIndemnise, StatutSinistre statut,
        boolean garantieAcquise, boolean horsDelai) {
}
