package fr.novaria.iard.quittance.batch.config;

import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

@Configuration
public class LanceurConfiguration {

    /** Lanceur asynchrone : l'API répond immédiatement et l'écran suit l'avancement. */
    @Bean
    JobLauncher lanceurAsynchrone(JobRepository depot) throws Exception {
        TaskExecutorJobLauncher lanceur = new TaskExecutorJobLauncher();
        lanceur.setJobRepository(depot);
        lanceur.setTaskExecutor(new SimpleAsyncTaskExecutor("traitement-"));
        lanceur.afterPropertiesSet();
        return lanceur;
    }
}
