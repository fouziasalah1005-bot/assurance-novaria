package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.PeriodeSuspension;
import fr.novaria.iard.sinistre.mapper.ContratProjeteMapper;
import fr.novaria.iard.sinistre.repository.ContratProjeteRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tient à jour la copie locale des contrats et l'historique de leurs suspensions. */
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
        mapper.mettreAJour(contrat, evenement, date);
    }
}
