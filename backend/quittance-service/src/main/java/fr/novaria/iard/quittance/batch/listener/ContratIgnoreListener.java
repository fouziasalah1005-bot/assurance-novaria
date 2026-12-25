package fr.novaria.iard.quittance.batch.listener;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.stereotype.Component;

/** Trace chaque contrat écarté (skip) pour qu'il soit corrigé. */
@Slf4j
@Component
public class ContratIgnoreListener implements SkipListener<ContratAFacturer, Quittance> {

    @Override
    public void onSkipInProcess(ContratAFacturer contrat, Throwable erreur) {
        log.warn("Contrat ignoré : {}", erreur.getMessage());
    }
}
