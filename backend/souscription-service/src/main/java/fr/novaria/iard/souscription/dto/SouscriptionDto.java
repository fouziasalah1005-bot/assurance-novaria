package fr.novaria.iard.souscription.dto;

import java.util.UUID;

/** Le contrat est déjà créé, en attente de signature. */
public record SouscriptionDto(UUID contratId, String numeroContrat, String referenceDevis) {
}
