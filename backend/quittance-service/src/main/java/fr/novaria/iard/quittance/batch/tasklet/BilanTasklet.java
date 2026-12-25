package fr.novaria.iard.quittance.batch.tasklet;

import fr.novaria.iard.quittance.service.QuittanceService;
import java.math.BigDecimal;
import java.time.YearMonth;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Étape « tasklet » : une action unique, le montant total du mois une fois la génération terminée. */
@Slf4j
@Component
@StepScope
public class BilanTasklet implements Tasklet {

    public static final String MONTANT = "montant";

    private final QuittanceService quittances;
    private final YearMonth periode;

    public BilanTasklet(QuittanceService quittances, @Value("#{jobParameters['periode']}") String periode) {
        this.quittances = quittances;
        this.periode = YearMonth.parse(periode);
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext contexte) {
        BigDecimal montant = quittances.montantTotal(periode);
        contribution.getStepExecution().getExecutionContext().putString(MONTANT, montant.toPlainString());
        log.info("Bilan {} : {} € de quittances", periode, montant);
        return RepeatStatus.FINISHED;
    }
}
