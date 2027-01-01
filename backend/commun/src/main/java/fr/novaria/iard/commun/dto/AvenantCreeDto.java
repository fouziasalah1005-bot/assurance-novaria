package fr.novaria.iard.commun.dto;

import java.time.LocalDate;

/** Réponse de contrat-service à l'enregistrement d'un avenant. */
public record AvenantCreeDto(String numero, LocalDate dateEffet) {
}
