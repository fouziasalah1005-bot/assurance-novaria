package fr.novaria.iard.quittance.batch.config;

import fr.novaria.iard.quittance.batch.listener.CauseEchecListener;
import fr.novaria.iard.quittance.batch.listener.ContratIgnoreListener;
import fr.novaria.iard.quittance.batch.listener.ReessaiListener;
import fr.novaria.iard.quittance.batch.processor.CalculQuittanceProcessor;
import fr.novaria.iard.quittance.batch.reader.ContratAFacturerReader;
import fr.novaria.iard.quittance.batch.tasklet.BilanTasklet;
import fr.novaria.iard.quittance.batch.writer.EcritureQuittancesWriter;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.exception.AnomalieFacturationException;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.transaction.PlatformTransactionManager;

/** Job « generationQuittances » : génération par lots de 500 (chunk), puis bilan du mois (tasklet). */
@Configuration
public class GenerationQuittancesConfiguration {

    public static final String NOM = "generationQuittances";
    public static final int TAILLE_LOT = 500;
    private static final int ANOMALIES_MAX = 100;

    @Bean(NOM)
    Job generationQuittances(JobRepository depot, Step etapeGeneration, Step etapeBilan, CauseEchecListener causeEchec) {
        return new JobBuilder(NOM, depot).listener(causeEchec).start(etapeGeneration).next(etapeBilan).build();
    }

    @Bean
    Step etapeGeneration(JobRepository depot, PlatformTransactionManager tx, ContratAFacturerReader reader,
                         CalculQuittanceProcessor processor, EcritureQuittancesWriter writer,
                         ContratIgnoreListener contratsIgnores, ReessaiListener reessais) {
        return new StepBuilder("etapeGeneration", depot)
                .<ContratAFacturer, Quittance>chunk(TAILLE_LOT, tx)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .faultTolerant()
                // Erreur passagère (délai dépassé, verrou) : le lot est annulé puis rejoué, 3 essais au total
                .retry(TransientDataAccessException.class)
                .retryLimit(PolitiqueReessai.ESSAIS_MAX)
                .backOffPolicy(PolitiqueReessai.attenteCroissante())
                .listener(reessais)
                // Erreur définitive (IBAN incorrect) : le contrat est écarté, le lot continue. Au 101e, le job échoue
                .skip(AnomalieFacturationException.class)
                .skipLimit(ANOMALIES_MAX)
                .listener(contratsIgnores)
                .build();
    }

    /** Étape de type tasklet : exécutée une seule fois, après la réussite de la génération. */
    @Bean
    Step etapeBilan(JobRepository depot, PlatformTransactionManager tx, BilanTasklet bilan) {
        return new StepBuilder("etapeBilan", depot).tasklet(bilan, tx).build();
    }
}
