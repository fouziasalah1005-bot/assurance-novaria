package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.entity.ConditionsGarantie;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.PeriodeSuspension;
import fr.novaria.iard.sinistre.mapper.ContratProjeteMapper;
import fr.novaria.iard.sinistre.repository.ContratProjeteRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tient à jour la copie locale des contrats et l'historique de leurs suspensions et de leurs garanties. */
@Service
@RequiredArgsConstructor
public class ContratProjeteService {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final ContratProjeteRepository contrats;
    private final ContratProjeteMapper mapper;

    @Transactional
    public void synchroniser(ContratEvenement evenement, Instant date) {
        contrats.findById(evenement.contratId()).ifPresentOrElse(
                connu -> appliquer(connu, evenement, date),
                () -> contrats.save(mapper.versEntite(evenement, date)));
    }

    /** Ignore un évènement plus ancien que l'état connu (rejeu ou doublon Kafka). */
    void appliquer(ContratProjete contrat, ContratEvenement evenement, Instant date) {
        if (date.isBefore(contrat.getMajLe())) {
            return;
        }
        if (contrat.getSuspenduDepuis() != null && evenement.suspenduDepuis() == null) {
            contrat.getSuspensionsPassees().add(
                    new PeriodeSuspension(contrat.getSuspenduDepuis(), LocalDate.ofInstant(date, PARIS)));
        }
        garderAnciennesConditions(contrat, evenement, LocalDate.ofInstant(date, PARIS));
        mapper.mettreAJour(contrat, evenement, date);
    }

    /** Avenant : les conditions remplacées restent valables jusqu'au soir. Deux avenants le même jour : la 1re valeur suffit. */
    private static void garderAnciennesConditions(ContratProjete contrat, ContratEvenement evenement, LocalDate jour) {
        boolean inchangees = Set.of(contrat.getGaranties().split(",")).equals(evenement.garanties())
                && contrat.getFranchise().compareTo(evenement.franchise()) == 0;
        if (!inchangees && contrat.getConditionsPassees().stream().noneMatch(c -> c.jusquAu().equals(jour))) {
            contrat.getConditionsPassees().add(
                    new ConditionsGarantie(contrat.getGaranties(), contrat.getFranchise(), jour));
        }
    }
}
