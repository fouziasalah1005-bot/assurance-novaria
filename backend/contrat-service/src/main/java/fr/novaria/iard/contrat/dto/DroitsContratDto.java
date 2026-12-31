package fr.novaria.iard.contrat.dto;

import java.time.LocalDate;

/** Ce que l'assuré peut faire de son contrat aujourd'hui, calculé par CycleVieContratService. */
public record DroitsContratDto(LocalDate finRenonciation, boolean renonciationPossible, boolean resiliationPossible,
                               LocalDate resiliablePartirDu, boolean modificationPossible) {
}
