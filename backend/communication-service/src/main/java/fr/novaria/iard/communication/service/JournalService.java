package fr.novaria.iard.communication.service;

import fr.novaria.iard.communication.dto.EvenementJournalDto;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.mapper.EvenementJournalMapper;
import fr.novaria.iard.communication.repository.JournalRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Journal des messages Kafka, qui sert aussi à écarter les doublons. */
@Service
@RequiredArgsConstructor
public class JournalService {

    private static final int LIMITE_MAX = 100;

    private final JournalRepository journal;
    private final EvenementJournalMapper mapper;

    @Transactional(readOnly = true)
    public List<EvenementJournalDto> derniers(String topic, int limite) {
        return journal.derniers(topic, Limit.of(Math.clamp(limite, 1, LIMITE_MAX))).stream()
                .map(mapper::versDto).toList();
    }

    /** Renvoie faux si l'évènement a déjà été traité. */
    @Transactional
    public boolean journaliser(MessageRecuDto message, String contenu) {
        if (journal.existsById(message.evenement().id())) {
            return false;
        }
        journal.save(mapper.versEntite(message, contenu, Instant.now()));
        return true;
    }
}
