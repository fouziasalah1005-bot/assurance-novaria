package fr.novaria.iard.quittance.batch.processor;

import fr.novaria.iard.quittance.service.RelanceService;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Étape « process » des relances : une quittance qui n'a pas changé d'étape est filtrée (null). */
@Component
@StepScope
public class RelanceProcessor implements ItemProcessor<UUID, UUID> {

    private final RelanceService relances;
    private final LocalDate date;

    public RelanceProcessor(RelanceService relances, @Value("#{jobParameters['date']}") LocalDate date) {
        this.relances = relances;
        this.date = date;
    }

    @Override
    public UUID process(UUID id) {
        return relances.relancer(id, date) ? id : null;
    }
}
