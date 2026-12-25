package fr.novaria.iard.quittance.batch.listener;

import fr.novaria.iard.quittance.batch.config.PolitiqueReessai;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;
import org.springframework.stereotype.Component;

/** Trace chaque nouvel essai (retry) après une erreur passagère. */
@Slf4j
@Component
public class ReessaiListener implements RetryListener {

    @Override
    public <T, E extends Throwable> void onError(RetryContext contexte, RetryCallback<T, E> action, Throwable erreur) {
        if (erreur instanceof TransientDataAccessException) {
            log.warn("Erreur passagère, essai {} sur {} : {}", contexte.getRetryCount(), PolitiqueReessai.ESSAIS_MAX,
                    erreur.getMessage());
        }
    }
}
