package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.sinistre.dto.AnalyseCouvertureDto;
import fr.novaria.iard.sinistre.entity.ConditionsGarantie;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Le contrat couvrait-il ce sinistre à sa date, et la déclaration est-elle dans les délais ? */
@Service
public class AnalyseCouvertureService {

    public AnalyseCouvertureDto analyser(ContratProjete contrat, TypeSinistre type, LocalDate survenance,
                                         LocalDate declaration) {
        boolean horsDelai = declaration.isAfter(dateLimite(survenance, type.getDelaiJoursOuvres()));
        String refus = motifDeNonGarantie(contrat, type, survenance);
        if (refus != null) {
            return new AnalyseCouvertureDto(false, horsDelai, refus);
        }
        return new AnalyseCouvertureDto(true, horsDelai, horsDelai
                ? "Garantie acquise, mais déclaration après le délai de %d jours ouvrés : à apprécier."
                        .formatted(type.getDelaiJoursOuvres())
                : "Garantie acquise à la date du sinistre et déclaration dans les délais.");
    }

    private static String motifDeNonGarantie(ContratProjete contrat, TypeSinistre type, LocalDate survenance) {
        if (survenance.isBefore(contrat.getDateEffet())) {
            return "Sinistre antérieur à la date d'effet du contrat.";
        }
        if (contrat.getDateFin() != null && !survenance.isBefore(contrat.getDateFin())) {
            return "Sinistre postérieur à la fin du contrat.";
        }
        if (suspenduLe(contrat, survenance)) {
            return "Garanties suspendues pour impayé à la date du sinistre.";
        }
        if (!Set.of(conditionsLe(contrat, survenance).garanties().split(",")).contains(type.getGarantie())) {
            return "La formule en vigueur à la date du sinistre n'inclut pas la garantie nécessaire (%s).".formatted(type.getLibelle());
        }
        return null;
    }

    /** Un avenant ne change rien au passé : le sinistre garde les garanties et la franchise de son jour. */
    static ConditionsGarantie conditionsLe(ContratProjete contrat, LocalDate jour) {
        return contrat.getConditionsPassees().stream()
                .filter(c -> !jour.isAfter(c.jusquAu()))
                .min(Comparator.comparing(ConditionsGarantie::jusquAu))
                .orElseGet(() -> new ConditionsGarantie(contrat.getGaranties(), contrat.getFranchise(), null));
    }

    /** Le paiement ne rétablit pas les garanties pour le passé. */
    private static boolean suspenduLe(ContratProjete contrat, LocalDate jour) {
        return contrat.getSuspenduDepuis() != null && !jour.isBefore(contrat.getSuspenduDepuis())
                || contrat.getSuspensionsPassees().stream()
                        .anyMatch(p -> !jour.isBefore(p.debut()) && !jour.isAfter(p.fin()));
    }

    /** Simplification : les week-ends sont exclus, pas les jours fériés. */
    private static LocalDate dateLimite(LocalDate survenance, int joursOuvres) {
        LocalDate date = survenance;
        for (int restants = joursOuvres; restants > 0; ) {
            date = date.plusDays(1);
            if (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                restants--;
            }
        }
        return date;
    }
}
