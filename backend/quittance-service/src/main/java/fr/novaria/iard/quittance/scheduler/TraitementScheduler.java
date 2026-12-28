package fr.novaria.iard.quittance.scheduler;

import fr.novaria.iard.quittance.service.TraitementService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Déclenchements automatiques ; les horaires sont dans application.yml. Sur Kubernetes, les deux premiers sont
 * désactivés (« - ») : des CronJobs appellent l'API à la place. La surveillance reste active dans chaque pod.
 */
@Component
@RequiredArgsConstructor
public class TraitementScheduler {

    private final TraitementService traitements;

    @Scheduled(cron = "${iard.traitements.cron-generation}", zone = "Europe/Paris")
    void generationMensuelle() {
        traitements.planifierGeneration(null);
    }

    @Scheduled(cron = "${iard.traitements.cron-relances}", zone = "Europe/Paris")
    void relancesQuotidiennes() {
        traitements.planifierRelances(null);
    }

    @Scheduled(initialDelay = 30_000, fixedDelay = 30_000)
    void reprendreInterrompues() {
        traitements.reprendreInterrompues();
    }
}
