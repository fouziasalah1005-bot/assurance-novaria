package fr.novaria.iard.quittance.scheduler;

import fr.novaria.iard.quittance.service.TraitementService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Surveillance, active dans chaque pod : reprend un traitement interrompu par l'arrêt d'un pod.
 * Aucun horaire ici : ils sont dans les CronJobs Kubernetes (k8s/base/quittance-cronjobs.yaml), qui appellent l'API.
 */
@Component
@RequiredArgsConstructor
public class TraitementScheduler {

    private final TraitementService traitements;

    @Scheduled(initialDelay = 30_000, fixedDelay = 30_000)
    void reprendreInterrompues() {
        traitements.reprendreInterrompues();
    }
}
