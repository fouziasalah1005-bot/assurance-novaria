package fr.novaria.iard.quittance.service;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.quittance.batch.config.GenerationQuittancesConfiguration;
import fr.novaria.iard.quittance.batch.config.RelancesImpayesConfiguration;
import fr.novaria.iard.quittance.dto.EtatTraitementDto;
import fr.novaria.iard.quittance.dto.ExecutionDto;
import fr.novaria.iard.quittance.dto.SuiviTraitementsDto;
import fr.novaria.iard.quittance.enums.EtatTraitement;
import fr.novaria.iard.quittance.mapper.ExecutionMapper;
import fr.novaria.iard.quittance.repository.ContratAFacturerRepository;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.stereotype.Service;

/** Lecture de l'historique Spring Batch (JobRepository). */
@Service
@RequiredArgsConstructor
public class SuiviTraitementService {

    private static final int EXECUTIONS_AFFICHEES = 10;

    private final JobExplorer historique;
    private final ContratAFacturerRepository contrats;
    private final ExecutionMapper mapper;

    public SuiviTraitementsDto suivre() {
        return new SuiviTraitementsDto(contrats.countByActifTrue(), dernieresExecutions());
    }

    public List<ExecutionDto> dernieresExecutions() {
        return Stream.of(GenerationQuittancesConfiguration.NOM, RelancesImpayesConfiguration.NOM)
                .flatMap(nom -> historique.getJobInstances(nom, 0, EXECUTIONS_AFFICHEES).stream())
                .map(historique::getJobExecutions)
                .flatMap(Collection::stream)
                .sorted(Comparator.comparing(JobExecution::getId).reversed())
                .limit(EXECUTIONS_AFFICHEES)
                .map(e -> mapper.versDto(e, estUneReprise(e), reprenable(e)))
                .toList();
    }

    /** Suit l'instance, et non une seule exécution : après l'arrêt d'un pod, la reprise porte un autre numéro. */
    public EtatTraitementDto etat(long id) {
        JobExecution execution = historique.getJobExecution(id);
        if (execution == null) {
            throw new RessourceIntrouvableException("Exécution", id);
        }
        JobExecution derniere = historique.getLastJobExecution(execution.getJobInstance());
        EtatTraitement etat = switch (derniere.getStatus()) {
            case COMPLETED -> EtatTraitement.TERMINE;
            case STARTING, STARTED, STOPPING -> EtatTraitement.EN_COURS;
            default -> EtatTraitement.EN_ECHEC;
        };
        return new EtatTraitementDto(derniere.getId(), etat);
    }

    /** Seule la dernière exécution d'une instance peut être reprise, et seulement si elle a échoué. */
    public boolean reprenable(JobExecution execution) {
        return execution.getStatus() == BatchStatus.FAILED
                && execution.getId().equals(historique.getLastJobExecution(execution.getJobInstance()).getId());
    }

    private boolean estUneReprise(JobExecution execution) {
        return historique.getJobExecutions(execution.getJobInstance()).stream()
                .anyMatch(autre -> autre.getId() < execution.getId());
    }
}
