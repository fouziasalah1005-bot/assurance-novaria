package fr.novaria.iard.communication.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.service.EvenementService;
import java.time.Instant;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EvenementConsommateurTest {

    private static final Evenement MESSAGE = new Evenement(UUID.randomUUID(), "SINISTRE_DECLARE", "s1",
            Instant.parse("2026-03-02T09:00:00Z"), "corr-1", JsonNodeFactory.instance.objectNode());

    private final EvenementService service = mock(EvenementService.class);
    private final EvenementConsommateur consommateur = new EvenementConsommateur(service);

    @Test
    @DisplayName("Chaque topic est confié au bon traitement, avec sa position dans Kafka")
    void aiguillage() {
        // When
        consommateur.sinistre(recu(Topics.SINISTRES, MESSAGE));

        // Then
        ArgumentCaptor<MessageRecuDto> message = ArgumentCaptor.forClass(MessageRecuDto.class);
        verify(service).traiterSinistre(message.capture());
        assertThat(message.getValue()).extracting(MessageRecuDto::topic, MessageRecuDto::partition, MessageRecuDto::position)
                .containsExactly(Topics.SINISTRES, 2, 42L);
        assertThat(message.getValue().evenement().type()).isEqualTo("SINISTRE_DECLARE");

        // When / Then : les autres topics
        consommateur.contrat(recu(Topics.CONTRATS, MESSAGE));
        verify(service).traiterContrat(any());
        consommateur.quittance(recu(Topics.QUITTANCES, MESSAGE));
        verify(service).traiterQuittance(any());
        consommateur.notification(recu(Topics.NOTIFICATIONS, MESSAGE));
        verify(service).traiterDemande(any());
    }

    private static ConsumerRecord<String, Evenement> recu(String topic, Evenement contenu) {
        return new ConsumerRecord<>(topic, 2, 42L, "s1", contenu);
    }
}
