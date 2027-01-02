package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.EtapeSinistre;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.exception.DeclarationInvalideException;
import fr.novaria.iard.sinistre.mapper.SinistreMapper;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Règles de la déclaration : date, type de sinistre et analyse de couverture. La suite du dossier se passe dans Indemnia. */
@Service
@RequiredArgsConstructor
public class DeclarationService {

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
}
