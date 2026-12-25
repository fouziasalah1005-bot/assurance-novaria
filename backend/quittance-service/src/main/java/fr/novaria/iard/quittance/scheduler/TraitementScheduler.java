package fr.novaria.iard.quittance.scheduler;

import fr.novaria.iard.quittance.service.TraitementService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Déclenchements automatiques ; les horaires sont dans application.yml. */
@Component
@RequiredArgsConstructor
public class TraitementScheduler {

    private final TraitementService traitements;

    @Scheduled(cron = "${iard.traitements.cron-generation}", zone = "Europe/Paris")
    void generationMensuelle() {
        traitements.genererMoisSuivant();
    }

    @Scheduled(cron = "${iard.traitements.cron-relances}", zone = "Europe/Paris")
    void relancesQuotidiennes() {
        traitements.relancerImpayesDuJour();
    }

    @Scheduled(initialDelay = 30_000, fixedDelay = 30_000)
    void reprendreInterrompues() {
        traitements.reprendreInterrompues();
    }
}
