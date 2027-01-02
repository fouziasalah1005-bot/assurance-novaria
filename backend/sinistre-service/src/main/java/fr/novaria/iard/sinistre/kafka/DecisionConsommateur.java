package fr.novaria.iard.sinistre.kafka;

import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.sinistre.service.SinistreService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reçoit les réponses d'Indemnia, l'application de gestion des sinistres. */
@Component
@RequiredArgsConstructor
public class DecisionConsommateur {

    private final SinistreService service;
    private final LecteurEvenements lecteur;

    @KafkaListener(topics = Topics.DECISIONS)
    void recevoir(Evenement evenement) {
        service.appliquer(lecteur.donnees(evenement, DecisionEvenement.class), evenement.date());
    }
}
