package fr.novaria.iard.quittance.batch.listener;

import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;

/** Enregistre la cause d'origine d'un échec : la trace complète, tronquée en base, reste sur l'étape. */
@Component
public class CauseEchecListener implements JobExecutionListener {

    @Override
    public void afterJob(JobExecution execution) {
        execution.getAllFailureExceptions().stream().findFirst().map(NestedExceptionUtils::getMostSpecificCause)
                .ifPresent(cause -> execution.setExitStatus(new ExitStatus(ExitStatus.FAILED.getExitCode(),
                        cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage())));
    }
}
