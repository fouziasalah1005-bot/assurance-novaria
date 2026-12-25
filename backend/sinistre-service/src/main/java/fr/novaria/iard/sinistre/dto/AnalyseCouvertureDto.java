package fr.novaria.iard.sinistre.dto;

/** Première analyse automatique, remise au gestionnaire qui garde la décision finale. */
public record AnalyseCouvertureDto(boolean garantieAcquise, boolean horsDelai, String explication) {
}
