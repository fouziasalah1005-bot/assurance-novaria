package fr.novaria.iard.commun.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.entity.MessageSortant;
import fr.novaria.iard.commun.repository.MessageSortantRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Envoie les messages en attente vers Kafka, puis les supprime une fois l'accusé de réception obtenu. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.outbox.actif", matchIfMissing = true)
public class RelaisOutbox {

    private final MessageSortantRepository messages;
    private final KafkaTemplate<String, Object> kafka;
    private final ObjectMapper json;

    @Scheduled(fixedDelayString = "${iard.outbox.delai-ms:500}")
    @Transactional
    public void relayer() throws Exception {
        if (!messages.prendreVerrou()) {
            return;
        }
        List<MessageSortant> lot = messages.findTop200ByOrderById();
        if (lot.isEmpty()) {
            return;
        }
        List<CompletableFuture<?>> envois = new ArrayList<>();
        for (MessageSortant m : lot) {
            envois.add(kafka.send(m.getTopic(), m.getCle(), json.readValue(m.getContenu(), Evenement.class)));
        }
        // En cas d'échec, l'exception annule la suppression : le lot sera renvoyé (« au moins une fois »)
        CompletableFuture.allOf(envois.toArray(CompletableFuture[]::new)).get(20, TimeUnit.SECONDS);
        messages.deleteAllInBatch(lot);
        log.info("{} évènement(s) publié(s) sur Kafka", lot.size());
    }
}
