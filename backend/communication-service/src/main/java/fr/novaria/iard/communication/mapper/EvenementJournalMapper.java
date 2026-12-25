package fr.novaria.iard.communication.mapper;

import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.communication.dto.EvenementJournalDto;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.entity.EvenementJournal;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class EvenementJournalMapper {

    public EvenementJournal versEntite(MessageRecuDto message, String contenu, Instant recuLe) {
        Evenement e = message.evenement();
        return new EvenementJournal(e.id(), message.topic(), message.partition(), message.position(), e.cle(),
                e.type(), e.correlationId(), contenu, e.date(), recuLe);
    }

    public EvenementJournalDto versDto(EvenementJournal e) {
        return new EvenementJournalDto(e.getEvenementId(), e.getTopic(), e.getPartitionNo(), e.getPosition(),
                e.getCle(), e.getType(), e.getCorrelationId(), e.getEmisLe(),
                Duration.between(e.getEmisLe(), e.getRecuLe()).toMillis(), e.getContenu());
    }
}
