package fr.novaria.iard.quittance.service;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.quittance.batch.config.GenerationQuittancesConfiguration;
import fr.novaria.iard.quittance.batch.config.RelancesImpayesConfiguration;
import fr.novaria.iard.quittance.batch.writer.IncidentSimuleWriter;
import fr.novaria.iard.quittance.dto.LancementDto;
import fr.novaria.iard.quittance.enums.IncidentSimule;
import fr.novaria.iard.quittance.exception.TraitementImpossibleException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Lancement et reprise des traitements Spring Batch. */
@Slf4j
@Service
public class TraitementService {

    /** Au-delà, une instance interrompue n'est plus reprise automatiquement. */
    private static final int EXECUTIONS_MAX = 3;

    private final JobLauncher lanceur;
    private final JobExplorer historique;
    private final JobRepository depot;
    private final Job generation;
    private final Job relances;
    private final SuiviTraitementService suivi;
    private final Clock horloge;
    private final Duration delaiInactivite;
    private final boolean demo;

    public TraitementService(@Qualifier("lanceurAsynchrone") JobLauncher lanceur, JobExplorer historique,
                             JobRepository depot, @Qualifier(GenerationQuittancesConfiguration.NOM) Job generation,
                             @Qualifier(RelancesImpayesConfiguration.NOM) Job relances, SuiviTraitementService suivi,
                             Clock horloge, @Value("${iard.traitements.delai-inactivite}") Duration delaiInactivite,
                             @Value("${iard.demo:false}") boolean demo) {
        this.lanceur = lanceur;
        this.historique = historique;
        this.depot = depot;
        this.generation = generation;
        this.relances = relances;
        this.suivi = suivi;
        this.horloge = horloge;
        this.delaiInactivite = delaiInactivite;
        this.demo = demo;
    }

    /** Lancement manuel : un horodatage autorise la relance (l'écriture reste idempotente). */
    public LancementDto genererQuittances(YearMonth periode, IncidentSimule incident) {
        if (incident != IncidentSimule.AUCUN && !demo) {
            throw new TraitementImpossibleException("SIMULATION_INTERDITE",
                    "La simulation d'incident est réservée à la démonstration.");
        }
        refuserSiEnCours(generation);
        return new LancementDto(executer(generation, parametresGeneration(periode)
                .addString(IncidentSimuleWriter.PARAMETRE, incident.name(), false)
                .addLong("lancement", horloge.millis()).toJobParameters()));
    }

    public LancementDto relancerImpayes(LocalDate date) {
        refuserSiEnCours(relances);
        return new LancementDto(executer(relances, new JobParametersBuilder().addLocalDate("date", date)
                .addLong("lancement", horloge.millis()).toJobParameters()));
    }

    /** Lancement planifié : les paramètres identifient l'instance, donc un seul réplica l'exécute. */
    public void genererMoisSuivant() {
        executer(generation, parametresGeneration(YearMonth.now(horloge).plusMonths(1)).toJobParameters());
    }

    public void relancerImpayesDuJour() {
        executer(relances, new JobParametersBuilder().addLocalDate("date", LocalDate.now(horloge)).toJobParameters());
    }

    /** Mêmes paramètres, donc même instance : Spring Batch repart du dernier lot validé. */
    public LancementDto reprendre(long id) {
        JobExecution echec = historique.getJobExecution(id);
        if (echec == null) {
            throw new RessourceIntrouvableException("Exécution", id);
        }
        if (!suivi.reprenable(echec)) {
            throw new TraitementImpossibleException("REPRISE_IMPOSSIBLE",
                    "Seule la dernière exécution en échec d'un traitement peut être reprise.");
        }
        Job traitement = echec.getJobInstance().getJobName().equals(generation.getName()) ? generation : relances;
        refuserSiEnCours(traitement);
        return new LancementDto(executer(traitement, identifiants(echec)));
    }

    /**
     * Arrêt brutal du service : l'exécution reste « en cours » en base alors que plus personne ne la traite.
     * On se fie à l'absence de lot validé, et non au démarrage : un autre réplica peut être en train de travailler.
     */
    public void reprendreInterrompues() {
        LocalDateTime limite = maintenant().minus(delaiInactivite);
        for (Job traitement : List.of(generation, relances)) {
            for (JobExecution execution : historique.findRunningJobExecutions(traitement.getName())) {
                if (derniereActivite(execution).isBefore(limite)) {
                    reprendreInterrompue(traitement, execution);
                }
            }
        }
    }

    private void reprendreInterrompue(Job traitement, JobExecution execution) {
        try {
            cloturer(execution);
            if (historique.getJobExecutions(execution.getJobInstance()).size() < EXECUTIONS_MAX) {
                log.warn("Exécution {} interrompue : reprise automatique", execution.getId());
                executer(traitement, identifiants(execution));
            } else {
                log.error("Exécution {} interrompue {} fois : reprise manuelle nécessaire", execution.getId(),
                        EXECUTIONS_MAX);
            }
        } catch (RuntimeException e) {
            // Un autre réplica a pu s'en charger au même moment
            log.warn("Reprise automatique de l'exécution {} abandonnée : {}", execution.getId(), e.getMessage());
        }
    }

    private void cloturer(JobExecution execution) {
        ExitStatus echec = ExitStatus.FAILED.addExitDescription("Arrêt brutal du service pendant le traitement");
        for (StepExecution etape : execution.getStepExecutions()) {
            if (etape.getStatus().isRunning()) {
                etape.setStatus(BatchStatus.FAILED);
                etape.setExitStatus(echec);
                etape.setEndTime(maintenant());
                depot.update(etape);
            }
        }
        execution.setStatus(BatchStatus.FAILED);
        execution.setExitStatus(echec);
        execution.setEndTime(maintenant());
        depot.update(execution);
    }

    private long executer(Job traitement, JobParameters parametres) {
        try {
            return lanceur.run(traitement, parametres).getId();
        } catch (JobInstanceAlreadyCompleteException | JobExecutionAlreadyRunningException e) {
            log.info("Traitement {} déjà pris en charge par un autre réplica", traitement.getName());
            return -1;
        } catch (Exception e) {
            throw new IllegalStateException("Lancement impossible : " + traitement.getName(), e);
        }
    }

    private void refuserSiEnCours(Job traitement) {
        if (!historique.findRunningJobExecutions(traitement.getName()).isEmpty()) {
            throw new TraitementImpossibleException("TRAITEMENT_EN_COURS",
                    "Ce traitement est déjà en cours d'exécution.");
        }
    }

    private static JobParametersBuilder parametresGeneration(YearMonth periode) {
        return new JobParametersBuilder().addString("periode", periode.toString());
    }

    /** Les paramètres non identifiants (incident simulé) ne sont pas rejoués à la reprise. */
    private static JobParameters identifiants(JobExecution execution) {
        JobParametersBuilder parametres = new JobParametersBuilder();
        execution.getJobParameters().getParameters().forEach((nom, valeur) -> {
            if (valeur.isIdentifying()) {
                parametres.addJobParameter(nom, valeur);
            }
        });
        return parametres.toJobParameters();
    }

    /** Spring Batch met à jour l'étape à chaque lot validé. */
    private static LocalDateTime derniereActivite(JobExecution execution) {
        return Stream.concat(Stream.of(execution.getLastUpdated(), execution.getCreateTime()),
                        execution.getStepExecutions().stream().map(StepExecution::getLastUpdated))
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElseThrow();
    }

    private LocalDateTime maintenant() {
        return LocalDateTime.ofInstant(horloge.instant(), ZoneId.systemDefault());
    }
}
