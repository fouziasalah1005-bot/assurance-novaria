package fr.novaria.iard.contrat.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.OffsetDateTime;

/** Partie utile d'un webhook Yousign ; les autres champs sont ignorés. */
@JsonNaming(SnakeCaseStrategy.class)
public record WebhookYousignDto(String eventId, String eventName, Donnees data) {

    @JsonNaming(SnakeCaseStrategy.class)
    public record Donnees(Demande signatureRequest) {
    }

    @JsonNaming(SnakeCaseStrategy.class)
    public record Demande(String id, String status, OffsetDateTime completedAt) {
    }
}
