package fr.novaria.iard.contrat.kafka;

import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.contrat.service.ContratService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuittanceConsommateur {

    private final ContratService contrats;
    private final LecteurEvenements lecteur;

    @KafkaListener(topics = Topics.QUITTANCES)
    void recevoir(String message) {
        Evenement evenement = lecteur.lire(message);
        contrats.appliquerQuittance(evenement.type(), lecteur.donnees(evenement, QuittanceEvenement.class));
    }
}
