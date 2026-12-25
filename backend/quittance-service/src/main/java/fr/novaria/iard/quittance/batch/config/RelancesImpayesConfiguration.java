package fr.novaria.iard.quittance.batch.config;

import fr.novaria.iard.quittance.batch.listener.CauseEchecListener;
import fr.novaria.iard.quittance.batch.listener.ReessaiListener;
import fr.novaria.iard.quittance.batch.processor.RelanceProcessor;
import fr.novaria.iard.quittance.batch.reader.ImpayeReader;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.transaction.PlatformTransactionManager;

/** Job « relancesImpayes » : fait avancer la procédure légale, quittance par quittance. */
@Slf4j
@Configuration
public class RelancesImpayesConfiguration {

    public static final String NOM = "relancesImpayes";
    private static final int TAILLE_LOT = 50;

    @Bean(NOM)
    Job relancesImpayes(JobRepository depot, Step etapeRelances, CauseEchecListener causeEchec) {
        return new JobBuilder(NOM, depot).listener(causeEchec).start(etapeRelances).build();
    }

    @Bean
    Step etapeRelances(JobRepository depot, PlatformTransactionManager tx, ImpayeReader reader,
                       RelanceProcessor processor, ReessaiListener reessais) {
        return new StepBuilder("etapeRelances", depot)
                .<UUID, UUID>chunk(TAILLE_LOT, tx)
                .reader(reader)
                .processor(processor)
                .writer(lot -> log.info("{} quittance(s) relancée(s)", lot.size()))
                .faultTolerant()
                .retry(TransientDataAccessException.class)
                .retryLimit(PolitiqueReessai.ESSAIS_MAX)
                .backOffPolicy(PolitiqueReessai.attenteCroissante())
                .listener(reessais)
                .build();
    }
}
