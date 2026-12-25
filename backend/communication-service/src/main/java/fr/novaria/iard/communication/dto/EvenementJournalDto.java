package fr.novaria.iard.communication.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import java.time.Instant;
import java.util.UUID;

public record EvenementJournalDto(
        UUID id, String topic, int partition, long position, String cle, String type, String correlationId,
        Instant emisLe, long latenceMs, @JsonRawValue String donnees) {
}
