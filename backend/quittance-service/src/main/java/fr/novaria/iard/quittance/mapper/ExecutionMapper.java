package fr.novaria.iard.quittance.mapper;

import fr.novaria.iard.quittance.batch.config.GenerationQuittancesConfiguration;
import fr.novaria.iard.quittance.batch.tasklet.BilanTasklet;
import fr.novaria.iard.quittance.batch.writer.EcritureQuittancesWriter;
import fr.novaria.iard.quittance.dto.ExecutionDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.stereotype.Component;

/** Résume une exécution Spring Batch pour l'écran de suivi. */
@Component
public class ExecutionMapper {

    public ExecutionDto versDto(JobExecution e, boolean reprise, boolean reprenable) {
        boolean generation = e.getJobInstance().getJobName().equals(GenerationQuittancesConfiguration.NOM);
        Object parametre = e.getJobParameters().getParameter(generation ? "periode" : "date").getValue();
        long lus = 0;
        long ecrits = 0;
        long creees = 0;
        long filtres = 0;
        long anomalies = 0;
        long annulations = 0;
        BigDecimal montant = null; // renseigné par l'étape de bilan
        for (StepExecution etape : e.getStepExecutions()) {
            ExecutionContext contexte = etape.getExecutionContext();
            lus += etape.getReadCount();
            ecrits += etape.getWriteCount();
            creees += contexte.getLong(EcritureQuittancesWriter.CREEES, 0);
            filtres += etape.getFilterCount();
            anomalies += etape.getSkipCount();
            annulations += etape.getRollbackCount();
            if (contexte.containsKey(BilanTasklet.MONTANT)) {
                montant = new BigDecimal(contexte.getString(BilanTasklet.MONTANT));
            }
        }
        // Chaque anomalie écartée annule un lot ; les autres annulations sont des essais rejoués
        long nouveauxEssais = e.getStatus() == BatchStatus.COMPLETED ? Math.max(0, annulations - anomalies) : 0;
        String cause = e.getStatus() == BatchStatus.FAILED ? e.getExitStatus().getExitDescription() : null;
        return new ExecutionDto(e.getId(), e.getJobInstance().getJobName(), String.valueOf(parametre),
                e.getStatus().name(), instant(e.getStartTime()), instant(e.getEndTime()), lus, ecrits, creees, filtres,
                anomalies, montant, nouveauxEssais, reprise, reprenable, cause);
    }

    /** Spring Batch enregistre des dates sans fuseau : on y rattache celui du serveur. */
    private static Instant instant(LocalDateTime date) {
        return date == null ? null : date.atZone(ZoneId.systemDefault()).toInstant();
    }
}
