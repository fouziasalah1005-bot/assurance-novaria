package fr.novaria.iard.sinistre.mapper;

import fr.novaria.iard.commun.dto.DeclarationSinistre;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.sinistre.dto.AnalyseCouvertureDto;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.dto.EtapeSinistreDto;
import fr.novaria.iard.sinistre.dto.IndicateurSinistreDto;
import fr.novaria.iard.sinistre.dto.SinistreDetailDto;
import fr.novaria.iard.sinistre.dto.SinistreResumeDto;
import fr.novaria.iard.sinistre.dto.TypeSinistreDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.EtapeSinistre;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.repository.SinistreRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SinistreMapper {

    public Sinistre versEntite(String numero, ContratProjete contrat, DemandeDeclarationDto demande,
                               AnalyseCouvertureDto analyse, BigDecimal franchise, LocalDate declareLe) {
        return Sinistre.builder()
                .id(UUID.randomUUID())
                .numero(numero)
                .contratId(contrat.getId())
                .numeroContrat(contrat.getNumero())
                .assureId(contrat.getAssureId())
                .nomAssure(contrat.getNomAssure())
                .type(demande.type())
                .dateSurvenance(demande.dateSurvenance())
                .declareLe(declareLe)
                .lieu(demande.lieu().trim())
                .description(demande.description().trim())
                .montantEstime(demande.montantEstime())
                .franchise(franchise)
                .garantieAcquise(analyse.garantieAcquise())
                .horsDelai(analyse.horsDelai())
                .analyse(analyse.explication())
                .statut(StatutSinistre.DECLARE)
                .build();
    }

    public SinistreResumeDto versResumeDto(Sinistre s) {
        return new SinistreResumeDto(s.getId(), s.getNumero(), s.getNumeroContrat(), s.getNomAssure(),
                s.getType().getLibelle(), s.getDateSurvenance(), s.getDeclareLe(), s.getMontantEstime(),
                s.getMontantIndemnise(), s.getStatut(), s.isGarantieAcquise(), s.isHorsDelai());
    }

    public SinistreDetailDto versDetailDto(Sinistre s) {
        return new SinistreDetailDto(versResumeDto(s), s.getContratId(), s.getLieu(), s.getDescription(),
                s.getAnalyse(), s.getFranchise(), s.getMontantExpertise(), s.getVetuste(),
                s.getEtapes().stream().map(this::versEtapeDto).toList());
    }

    public TypeSinistreDto versTypeDto(TypeSinistre t) {
        return new TypeSinistreDto(t, t.getProduit(), t.getLibelle(), t.getGarantie(), t.getDelaiJoursOuvres());
    }

    public IndicateurSinistreDto versIndicateur(SinistreRepository.Repartition r) {
        return new IndicateurSinistreDto(r.getStatut(), r.getNombre(), r.getIndemnites());
    }

    /** Dossier complet : Indemnia n'a pas besoin de rappeler Novaria pour l'instruire. */
    public SinistreEvenement versDeclaration(Sinistre s) {
        return versEvenement(s, "", new DeclarationSinistre(s.getDateSurvenance(), s.getDeclareLe(), s.getLieu(),
                s.getDescription(), s.getMontantEstime(), s.getFranchise(), s.isHorsDelai(), s.getAnalyse()));
    }

    public SinistreEvenement versEvenement(Sinistre s, String commentaire) {
        return versEvenement(s, commentaire, null);
    }

    private static SinistreEvenement versEvenement(Sinistre s, String commentaire, DeclarationSinistre declaration) {
        return new SinistreEvenement(s.getId(), s.getNumero(), s.getNumeroContrat(), s.getAssureId(),
                s.getNomAssure(), s.getType().getLibelle(), s.getStatut().name(), s.isGarantieAcquise(),
                s.getMontantIndemnise(), commentaire, declaration);
    }

    private EtapeSinistreDto versEtapeDto(EtapeSinistre e) {
        return new EtapeSinistreDto(e.getStatut(), e.getDate(), e.getAuteur(), e.getCommentaire());
    }
}
