package fr.novaria.iard.quittance.batch.reader;

import fr.novaria.iard.quittance.service.RelanceService;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Étape « read » des relances : identifiants des quittances en retard à la date traitée. */
@Component
@StepScope
public class ImpayeReader extends ListItemReader<UUID> {

    public ImpayeReader(RelanceService relances, @Value("#{jobParameters['date']}") LocalDate date) {
        super(relances.aRelancer(date));
    }
}
