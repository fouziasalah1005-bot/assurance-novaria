package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import java.time.Instant;

public record EtapeSinistreDto(StatutSinistre statut, Instant date, String auteur, String commentaire) {
}
