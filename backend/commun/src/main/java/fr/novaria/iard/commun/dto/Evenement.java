package fr.novaria.iard.commun.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

/**
 * Enveloppe commune à tous les messages Kafka.
 *
 * @param id identifiant unique, utilisé par les consommateurs pour ignorer les doublons
 * @param cle clé de partition : l'ordre est garanti pour un même dossier
 */
public record Evenement(UUID id, String type, String cle, Instant date, String correlationId, JsonNode donnees) {
}
