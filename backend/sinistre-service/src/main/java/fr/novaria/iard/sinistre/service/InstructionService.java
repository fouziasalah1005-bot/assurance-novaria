package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.EtapeSinistre;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.exception.DeclarationInvalideException;
import fr.novaria.iard.sinistre.exception.InstructionImpossibleException;
import fr.novaria.iard.sinistre.mapper.SinistreMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Règles d'instruction : contrôle de la déclaration, enchaînement des étapes et calcul de l'indemnité. */
@Service
@RequiredArgsConstructor
public class InstructionService {

    private final AnalyseCouvertureService couverture;
    private final SinistreMapper mapper;

    public Sinistre ouvrir(String numero, ContratProjete contrat, DemandeDeclarationDto demande, LocalDate jour,
                           Instant instant) {
        if (demande.dateSurvenance().isAfter(jour)) {
            throw new DeclarationInvalideException("DATE_FUTURE",
                    "La date du sinistre ne peut pas être dans le futur.");
        }
        if (!demande.type().getProduit().equals(contrat.getProduit())) {
            throw new DeclarationInvalideException("TYPE_INCOMPATIBLE",
                    "« %s » ne correspond pas au contrat %s.".formatted(demande.type().getLibelle(), contrat.getNumero()));
        }
        Sinistre sinistre = mapper.versEntite(numero, contrat, demande,
                couverture.analyser(contrat, demande.type(), demande.dateSurvenance(), jour),
                AnalyseCouvertureService.conditionsLe(contrat, demande.dateSurvenance()).franchise(), jour);
        sinistre.getEtapes().add(
                new EtapeSinistre(sinistre.getStatut(), instant, contrat.getNomAssure(), "Déclaration en ligne"));
        return sinistre;
    }

    public void avancer(Sinistre sinistre, StatutSinistre cible, String commentaire, BigDecimal expertise,
                        Integer vetuste, String auteur, Instant instant) {
        if (!sinistre.getStatut().suivants().contains(cible)) {
            throw new InstructionImpossibleException("TRANSITION_INTERDITE",
                    "Un sinistre « %s » ne peut pas passer à « %s ».".formatted(sinistre.getStatut(), cible));
        }
        if (cible == StatutSinistre.REFUSE && commentaire.isBlank()) {
            throw new InstructionImpossibleException("MOTIF_OBLIGATOIRE", "Un refus doit être motivé auprès de l'assuré.");
        }
        if (cible == StatutSinistre.ACCEPTE) {
            accepter(sinistre, expertise, vetuste == null ? 0 : vetuste);
        }
        sinistre.setStatut(cible);
        sinistre.getEtapes().add(new EtapeSinistre(cible, instant, auteur, commentaire));
    }

    private static void accepter(Sinistre sinistre, BigDecimal expertise, int vetuste) {
        if (!sinistre.isGarantieAcquise()) {
            throw new InstructionImpossibleException("GARANTIE_NON_ACQUISE",
                    "Prise en charge impossible : " + sinistre.getAnalyse());
        }
        if (expertise == null) {
            throw new InstructionImpossibleException("MONTANT_OBLIGATOIRE", "Indiquez le montant retenu des dommages.");
        }
        sinistre.setMontantExpertise(expertise);
        sinistre.setVetuste(vetuste);
        sinistre.setMontantIndemnise(indemnite(expertise, vetuste, sinistre.getFranchise()));
    }

    /** Dommages, moins la vétusté, moins la franchise ; jamais négatif. */
    static BigDecimal indemnite(BigDecimal dommages, int vetuste, BigDecimal franchise) {
        BigDecimal valeur = dommages.multiply(BigDecimal.valueOf(100L - vetuste))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return valeur.subtract(franchise).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
