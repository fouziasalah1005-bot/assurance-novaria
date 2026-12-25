package fr.novaria.iard.quittance.batch.config;

import org.springframework.retry.backoff.BackOffPolicy;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;

/** Réessai commun aux deux traitements, en cas d'erreur passagère (verrou, délai dépassé). */
public final class PolitiqueReessai {

    public static final int ESSAIS_MAX = 3;

    private PolitiqueReessai() {
    }

    /** 200 ms, puis 400 ms : laisse à la base le temps de se libérer. */
    static BackOffPolicy attenteCroissante() {
        ExponentialBackOffPolicy attente = new ExponentialBackOffPolicy();
        attente.setInitialInterval(200);
        attente.setMultiplier(2);
        return attente;
    }
}
