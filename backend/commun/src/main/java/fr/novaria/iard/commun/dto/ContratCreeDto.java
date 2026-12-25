package fr.novaria.iard.commun.dto;

import java.util.UUID;

/** Réponse de contrat-service à la création d'un contrat. */
public record ContratCreeDto(UUID id, String numero) {
}
