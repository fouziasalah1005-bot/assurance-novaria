package fr.novaria.iard.quittance.service;

import fr.novaria.iard.commun.validation.ValidateurIban;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.exception.AnomalieFacturationException;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import fr.novaria.iard.quittance.repository.ContratAFacturerRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Détermine quels contrats facturer, et pour quelle période. */
@Service
@RequiredArgsConstructor
public class FacturationService {

    private static final UUID DEBUT = new UUID(0, 0);

    private final ContratAFacturerRepository contrats;
    private final QuittanceMapper mapper;

    /** Contrats suivants, dans l'ordre des identifiants ; « apres » vaut null pour la première page. */
    @Transactional(readOnly = true)
    public List<ContratAFacturer> contratsAFacturer(YearMonth periode, UUID apres, int nombre) {
        return contrats.aFacturer(periode.atEndOfMonth(), apres == null ? DEBUT : apres, Limit.of(nombre));
    }

    /** Quittance du mois, ou rien si aucune échéance du contrat ne tombe dans la période. */
    public Optional<Quittance> calculer(ContratAFacturer contrat, YearMonth periode) {
        controler(contrat);
        long mois = ChronoUnit.MONTHS.between(YearMonth.from(contrat.getDateEffet()), periode);
        int intervalle = switch (contrat.getFractionnement()) {
            case "MENSUEL" -> 1;
            case "TRIMESTRIEL" -> 3;
            case "SEMESTRIEL" -> 6;
            default -> 12;
        };
        if (mois < 0 || mois % intervalle != 0) {
            return Optional.empty();
        }
        LocalDate debut = contrat.getDateEffet().plusMonths(mois);
        if (contrat.getDateFin() != null && !debut.isBefore(contrat.getDateFin())) {
            return Optional.empty();
        }
        LocalDate fin = contrat.getDateEffet().plusMonths(mois + intervalle).minusDays(1);
        return Optional.of(mapper.versEntite(contrat, debut, fin));
    }

    /** Une donnée incorrecte écarte le contrat (skip), même sans échéance ce mois-ci : elle est signalée au plus tôt. */
    private static void controler(ContratAFacturer contrat) {
        if (contrat.getMontantEcheance().signum() <= 0) {
            throw AnomalieFacturationException.montantIncorrect(contrat.getNumero());
        }
        if (contrat.getIban() != null && !ValidateurIban.estValide(contrat.getIban())) {
            throw AnomalieFacturationException.ibanIncorrect(contrat.getNumero());
        }
    }
}
