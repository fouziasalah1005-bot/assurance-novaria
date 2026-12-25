package fr.novaria.iard.quittance.batch.writer;

import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.IncidentSimule;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Component;

/** Démonstration : provoque un incident au 5e lot, avant de laisser écrire le véritable writer. */
@Component
@RequiredArgsConstructor
public class IncidentSimuleWriter implements ItemWriter<Quittance>, StepExecutionListener {

    public static final String PARAMETRE = "incident";
    private static final int LOTS_AVANT_INCIDENT = 4;

    private final EcritureQuittancesWriter ecriture;
    private StepExecution etape;
    private IncidentSimule incident = IncidentSimule.AUCUN;

    @Override
    public void beforeStep(StepExecution execution) {
        etape = execution;
        incident = IncidentSimule.valueOf(execution.getJobParameters().getString(PARAMETRE, IncidentSimule.AUCUN.name()));
        ecriture.beforeStep(execution);
    }

    @Override
    public void write(Chunk<? extends Quittance> lot) {
        if (incident != IncidentSimule.AUCUN && etape.getCommitCount() >= LOTS_AVANT_INCIDENT) {
            if (incident == IncidentSimule.PANNE) {
                throw new IllegalStateException("Panne simulée au 5e lot");
            }
            incident = IncidentSimule.AUCUN;
            throw new CannotAcquireLockException("Verrou simulé au 5e lot");
        }
        ecriture.write(lot);
    }
}
