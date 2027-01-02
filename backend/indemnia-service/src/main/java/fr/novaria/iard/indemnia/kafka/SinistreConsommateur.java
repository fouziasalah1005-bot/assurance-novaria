package fr.novaria.iard.indemnia.kafka;

import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.indemnia.service.DossierService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reçoit les sinistres déclarés dans Novaria. Les autres évènements du topic décrivent des étapes venues d'Indemnia. */
@Component
@RequiredArgsConstructor
public class SinistreConsommateur {

    private static final String DECLARATION = "SINISTRE_DECLARE";

    private final DossierService service;
    private final LecteurEvenements lecteur;

    @KafkaListener(topics = Topics.SINISTRES)
    void recevoir(Evenement evenement) {
        if (DECLARATION.equals(evenement.type())) {
            service.ouvrir(lecteur.donnees(evenement, SinistreEvenement.class), evenement.date());
        }
    }
}
