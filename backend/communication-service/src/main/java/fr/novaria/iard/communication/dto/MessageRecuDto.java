package fr.novaria.iard.communication.dto;

import fr.novaria.iard.commun.dto.Evenement;

/** Évènement métier accompagné de sa position dans Kafka. */
public record MessageRecuDto(String topic, int partition, long position, Evenement evenement) {
}
