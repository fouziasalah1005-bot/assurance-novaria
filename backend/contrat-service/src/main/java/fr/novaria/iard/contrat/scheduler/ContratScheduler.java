package fr.novaria.iard.contrat.scheduler;

import fr.novaria.iard.contrat.service.ContratService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ContratScheduler {

    private final ContratService contrats;

    /** Chaque nuit à 0 h 15 : les résiliations programmées prennent effet. */
    @Scheduled(cron = "0 15 0 * * *", zone = "Europe/Paris")
    void cloturerContratsEchus() {
        contrats.cloturerContratsEchus();
    }
}
