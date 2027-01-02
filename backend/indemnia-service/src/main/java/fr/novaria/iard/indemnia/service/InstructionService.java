package fr.novaria.iard.indemnia.service;

import fr.novaria.iard.indemnia.entity.Dossier;
import fr.novaria.iard.indemnia.entity.EtapeDossier;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import fr.novaria.iard.indemnia.exception.InstructionImpossibleException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.stereotype.Service;

/** Règles d'instruction : enchaînement des étapes, conditions d'une décision et calcul de l'indemnité. */
@Service
public class InstructionService {

    public void avancer(Dossier dossier, StatutDossier cible, String commentaire, BigDecimal expertise,
                        Integer vetuste, String auteur, Instant instant) {
        if (!dossier.getStatut().suivants().contains(cible)) {
            throw new InstructionImpossibleException("TRANSITION_INTERDITE",
                    "Un dossier « %s » ne peut pas passer à « %s ».".formatted(dossier.getStatut(), cible));
        }
        if (cible == StatutDossier.REFUSE && commentaire.isBlank()) {
            throw new InstructionImpossibleException("MOTIF_OBLIGATOIRE", "Un refus doit être motivé auprès de l'assuré.");
        }
        if (cible == StatutDossier.ACCEPTE) {
            accepter(dossier, expertise, vetuste == null ? 0 : vetuste);
        }
        dossier.setStatut(cible);
        dossier.getEtapes().add(new EtapeDossier(cible, instant, auteur, commentaire));
    }

    private static void accepter(Dossier dossier, BigDecimal expertise, int vetuste) {
        if (!dossier.isGarantieAcquise()) {
            throw new InstructionImpossibleException("GARANTIE_NON_ACQUISE",
                    "Prise en charge impossible : " + dossier.getAnalyse());
        }
        if (expertise == null) {
            throw new InstructionImpossibleException("MONTANT_OBLIGATOIRE", "Indiquez le montant retenu des dommages.");
        }
        dossier.setMontantExpertise(expertise);
        dossier.setVetuste(vetuste);
        dossier.setMontantIndemnise(indemnite(expertise, vetuste, dossier.getFranchise()));
    }

    /** Dommages, moins la vétusté, moins la franchise ; jamais négatif. */
    static BigDecimal indemnite(BigDecimal dommages, int vetuste, BigDecimal franchise) {
        BigDecimal valeur = dommages.multiply(BigDecimal.valueOf(100L - vetuste))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return valeur.subtract(franchise).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
