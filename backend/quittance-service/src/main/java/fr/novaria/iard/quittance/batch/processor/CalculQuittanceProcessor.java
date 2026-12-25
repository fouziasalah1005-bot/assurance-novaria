package fr.novaria.iard.quittance.batch.processor;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.service.FacturationService;
import java.time.YearMonth;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Étape « process » : confie le calcul au service ; sans échéance ce mois-ci, le contrat est filtré (null). */
@Component
@StepScope
public class CalculQuittanceProcessor implements ItemProcessor<ContratAFacturer, Quittance> {

    private final FacturationService facturation;
    private final YearMonth periode;

    public CalculQuittanceProcessor(FacturationService facturation,
                                    @Value("#{jobParameters['periode']}") String periode) {
        this.facturation = facturation;
        this.periode = YearMonth.parse(periode);
    }

    @Override
    public Quittance process(ContratAFacturer contrat) {
        return facturation.calculer(contrat, periode).orElse(null);
    }
}
