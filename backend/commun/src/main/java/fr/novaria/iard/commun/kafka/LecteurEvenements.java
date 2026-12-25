package fr.novaria.iard.commun.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.exception.MessageIllisibleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LecteurEvenements {

    private final ObjectMapper json;

    public Evenement lire(String message) {
        try {
            return json.readValue(message, Evenement.class);
        } catch (JsonProcessingException e) {
            // Inutile de réessayer un message illisible : il part directement dans le topic .DLT
            throw new MessageIllisibleException(e);
        }
    }

    public <T> T donnees(Evenement evenement, Class<T> type) {
        try {
            return json.treeToValue(evenement.donnees(), type);
        } catch (JsonProcessingException e) {
            throw new MessageIllisibleException(e);
        }
    }
}
