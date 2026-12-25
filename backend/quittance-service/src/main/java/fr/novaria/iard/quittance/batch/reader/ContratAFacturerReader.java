package fr.novaria.iard.quittance.batch.reader;

import fr.novaria.iard.quittance.batch.config.GenerationQuittancesConfiguration;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.service.FacturationService;
import java.time.YearMonth;
import java.util.Collections;
import java.util.Iterator;
import java.util.UUID;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemStreamReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Étape « read » : fournit les contrats un par un, chargés par pages de 500.
 * Le dernier identifiant lu est sauvegardé à chaque lot validé : une reprise repart de là.
 */
@Component
@StepScope
public class ContratAFacturerReader implements ItemStreamReader<ContratAFacturer> {

    private static final String DERNIER_LU = "dernierContratLu";

    private final FacturationService facturation;
    private final YearMonth periode;
    private Iterator<ContratAFacturer> page = Collections.emptyIterator();
    private UUID dernierLu;

    public ContratAFacturerReader(FacturationService facturation,
                                  @Value("#{jobParameters['periode']}") String periode) {
        this.facturation = facturation;
        this.periode = YearMonth.parse(periode);
    }

    @Override
    public void open(ExecutionContext contexte) {
        dernierLu = contexte.containsKey(DERNIER_LU) ? UUID.fromString(contexte.getString(DERNIER_LU)) : null;
    }

    @Override
    public ContratAFacturer read() {
        if (!page.hasNext()) {
            page = facturation.contratsAFacturer(periode, dernierLu, GenerationQuittancesConfiguration.TAILLE_LOT)
                    .iterator();
        }
        if (!page.hasNext()) {
            return null; // fin de la lecture
        }
        ContratAFacturer contrat = page.next();
        dernierLu = contrat.getId();
        return contrat;
    }

    @Override
    public void update(ExecutionContext contexte) {
        if (dernierLu != null) {
            contexte.putString(DERNIER_LU, dernierLu.toString());
        }
    }
}
