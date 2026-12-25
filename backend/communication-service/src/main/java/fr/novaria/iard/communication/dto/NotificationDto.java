package fr.novaria.iard.communication.dto;

import java.time.Instant;

public record NotificationDto(long id, String titre, String message, String lien, boolean lue, Instant creeLe) {
}
