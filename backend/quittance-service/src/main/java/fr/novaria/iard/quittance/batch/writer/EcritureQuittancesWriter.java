package fr.novaria.iard.quittance.batch.writer;

import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.service.QuittanceService;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

/** Étape « write » : transmet le lot au service et compte les quittances réellement créées. */
@Component
@RequiredArgsConstructor
public class EcritureQuittancesWriter implements ItemWriter<Quittance>, StepExecutionListener {

    public static final String CREEES = "creees";

    private final QuittanceService quittances;

    /** Après une reprise, le contexte sauvegardé est restauré : le compteur repart de zéro pour cette exécution. */
    @Override
    public void beforeStep(StepExecution execution) {
        execution.getExecutionContext().putLong(CREEES, 0);
    }

    @Override
    public void write(Chunk<? extends Quittance> lot) {
        int creees = quittances.emettre(new ArrayList<>(lot.getItems()));
        var contexte = StepSynchronizationManager.getContext();
        if (contexte != null) {
            ExecutionContext execution = contexte.getStepExecution().getExecutionContext();
            execution.putLong(CREEES, execution.getLong(CREEES, 0) + creees);
        }
    }
}
