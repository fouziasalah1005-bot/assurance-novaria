package fr.novaria.iard.communication.kafka;

import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.service.EvenementService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reçoit les 4 topics et confie chaque message au service. */
@Component
@RequiredArgsConstructor
public class EvenementConsommateur {

    private final EvenementService service;

    @KafkaListener(topics = Topics.CONTRATS)
    void contrat(ConsumerRecord<String, Evenement> message) {
        service.traiterContrat(lire(message));
    }

    @KafkaListener(topics = Topics.SINISTRES)
    void sinistre(ConsumerRecord<String, Evenement> message) {
        service.traiterSinistre(lire(message));
    }

    @KafkaListener(topics = Topics.QUITTANCES)
    void quittance(ConsumerRecord<String, Evenement> message) {
        service.traiterQuittance(lire(message));
    }

    @KafkaListener(topics = Topics.NOTIFICATIONS)
    void notification(ConsumerRecord<String, Evenement> message) {
        service.traiterDemande(lire(message));
    }

    private MessageRecuDto lire(ConsumerRecord<String, Evenement> message) {
        return new MessageRecuDto(message.topic(), message.partition(), message.offset(), message.value());
    }
}
