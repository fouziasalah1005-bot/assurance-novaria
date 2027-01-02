package fr.novaria.iard.indemnia.dto;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.time.Instant;

public record EtapeDossierDto(StatutDossier statut, Instant date, String auteur, String commentaire) {
}
