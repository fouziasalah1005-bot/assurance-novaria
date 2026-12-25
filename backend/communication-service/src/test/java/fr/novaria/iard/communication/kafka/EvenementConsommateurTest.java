package fr.novaria.iard.communication.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.json.JsonMapper;
import fr.novaria.iard.commun.exception.MessageIllisibleException;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.service.EvenementService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EvenementConsommateurTest {

    private static final String MESSAGE = """
            {"id":"00000000-0000-4000-8000-000000000001","type":"SINISTRE_DECLARE","cle":"s1",
             "date":"2026-03-02T09:00:00Z","correlationId":"corr-1","donnees":{}}""";

    private final EvenementService service = mock(EvenementService.class);
    private final EvenementConsommateur consommateur =
            new EvenementConsommateur(service, new LecteurEvenements(JsonMapper.builder().findAndAddModules().build()));

    @Test
    @DisplayName("Chaque topic est confié au bon traitement, avec sa position dans Kafka")
    void aiguillage() {
        consommateur.sinistre(recu(Topics.SINISTRES, MESSAGE));
        ArgumentCaptor<MessageRecuDto> message = ArgumentCaptor.forClass(MessageRecuDto.class);
        verify(service).traiterSinistre(message.capture());
        assertThat(message.getValue()).extracting(MessageRecuDto::topic, MessageRecuDto::partition, MessageRecuDto::position)
                .containsExactly(Topics.SINISTRES, 2, 42L);
        assertThat(message.getValue().evenement().type()).isEqualTo("SINISTRE_DECLARE");

        consommateur.contrat(recu(Topics.CONTRATS, MESSAGE));
        verify(service).traiterContrat(any());
        consommateur.quittance(recu(Topics.QUITTANCES, MESSAGE));
        verify(service).traiterQuittance(any());
        consommateur.notification(recu(Topics.NOTIFICATIONS, MESSAGE));
        verify(service).traiterDemande(any());
    }

    @Test
    @DisplayName("Un message illisible est signalé comme tel, pour partir dans le topic .DLT")
    void messageIllisible() {
        ConsumerRecord<String, String> casse = recu(Topics.SINISTRES, "{pas du json");
        assertThatThrownBy(() -> consommateur.sinistre(casse)).isInstanceOf(MessageIllisibleException.class);
        verifyNoInteractions(service);
    }

    private static ConsumerRecord<String, String> recu(String topic, String contenu) {
        return new ConsumerRecord<>(topic, 2, 42L, "s1", contenu);
    }
}
