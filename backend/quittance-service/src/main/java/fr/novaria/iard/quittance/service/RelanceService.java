package fr.novaria.iard.quittance.service;

import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Procédure légale d'impayé : mise en demeure, suspension des garanties, puis résiliation. */
@Service
@RequiredArgsConstructor
public class RelanceService {

    private static final int JOURS_AVANT_MISE_EN_DEMEURE = 10;
    private static final int JOURS_AVANT_SUSPENSION = 30;
    private static final int JOURS_AVANT_RESILIATION = 10;

    private final QuittanceRepository quittances;
    private final QuittanceService service;

    @Transactional(readOnly = true)
    public List<UUID> aRelancer(LocalDate jour) {
        return quittances.aRelancer(jour);
    }

    /** Renvoie vrai si la quittance a changé d'étape. */
    @Transactional
    public boolean relancer(UUID id, LocalDate jour) {
        Quittance quittance = quittances.findById(id).orElseThrow();
        boolean change = avancer(quittance, jour);
        if (change) {
            service.publier(switch (quittance.getStatut()) {
                case MISE_EN_DEMEURE -> "MISE_EN_DEMEURE";
                case GARANTIES_SUSPENDUES -> "GARANTIES_SUSPENDUES";
                default -> "RESILIATION_IMPAYE";
            }, quittance, jour);
        }
        return change;
    }

    /** Fait avancer la procédure d'une seule étape à la fois. */
    public boolean avancer(Quittance quittance, LocalDate jour) {
        switch (quittance.getStatut()) {
            case EMISE -> {
                if (jour.isAfter(quittance.getDateEcheance().plusDays(JOURS_AVANT_MISE_EN_DEMEURE))) {
                    quittance.setStatut(StatutQuittance.MISE_EN_DEMEURE);
                    quittance.setMiseEnDemeureLe(jour);
                    return true;
                }
            }
            case MISE_EN_DEMEURE -> {
                if (jour.isAfter(quittance.getMiseEnDemeureLe().plusDays(JOURS_AVANT_SUSPENSION))) {
                    quittance.setStatut(StatutQuittance.GARANTIES_SUSPENDUES);
                    quittance.setSuspendueLe(jour);
                    return true;
                }
            }
            case GARANTIES_SUSPENDUES -> {
                if (jour.isAfter(quittance.getSuspendueLe().plusDays(JOURS_AVANT_RESILIATION))) {
                    quittance.setStatut(StatutQuittance.RESILIATION);
                    return true;
                }
            }
            default -> { /* payée, annulée ou résiliée : plus de relance */ }
        }
        return false;
    }
}
