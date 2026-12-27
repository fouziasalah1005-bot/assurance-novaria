package fr.novaria.iard.commun.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.config.CorrelationFiltre;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.entity.MessageSortant;
import fr.novaria.iard.commun.repository.MessageSortantRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Patron « transactional outbox » : écrit l'évènement en base avec la donnée métier.
 * Si la transaction échoue, rien n'est publié ; si Kafka est indisponible, rien n'est perdu.
 */
@Component
@RequiredArgsConstructor
public class PublicateurEvenements {

    private final MessageSortantRepository messages;
    private final ObjectMapper json;
    private final ConvertisseurAvro avro;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publier(String topic, String type, String cle, Object donnees) {
        Instant maintenant = Instant.now();
        Evenement evenement = new Evenement(UUID.randomUUID(), type, cle, maintenant,
                MDC.get(CorrelationFiltre.CLE), json.valueToTree(donnees));
        // Un évènement hors contrat est refusé ici, avec l'action métier, et non plus tard dans l'outbox
        avro.versAvro(topic, evenement);
        try {
            messages.save(new MessageSortant(topic, cle, json.writeValueAsString(evenement), maintenant));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Évènement non sérialisable : " + type, e);
        }
    }
}
