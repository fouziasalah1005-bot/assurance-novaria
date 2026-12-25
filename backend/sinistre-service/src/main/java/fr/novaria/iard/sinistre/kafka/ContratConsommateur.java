package fr.novaria.iard.sinistre.kafka;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.sinistre.service.ContratProjeteService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ContratConsommateur {

    private final ContratProjeteService contrats;
    private final LecteurEvenements lecteur;

    @KafkaListener(topics = Topics.CONTRATS)
    void recevoir(String message) {
        Evenement evenement = lecteur.lire(message);
        contrats.synchroniser(lecteur.donnees(evenement, ContratEvenement.class), evenement.date());
    }
}
