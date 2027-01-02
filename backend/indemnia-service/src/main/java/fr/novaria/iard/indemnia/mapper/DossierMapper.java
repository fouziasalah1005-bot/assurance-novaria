package fr.novaria.iard.indemnia.mapper;

import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.DeclarationSinistre;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.indemnia.dto.DossierDetailDto;
import fr.novaria.iard.indemnia.dto.DossierResumeDto;
import fr.novaria.iard.indemnia.dto.EtapeDossierDto;
import fr.novaria.iard.indemnia.dto.IndicateurDossierDto;
import fr.novaria.iard.indemnia.entity.Dossier;
import fr.novaria.iard.indemnia.entity.EtapeDossier;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import fr.novaria.iard.indemnia.repository.DossierRepository;
import org.springframework.stereotype.Component;

@Component
public class DossierMapper {

    public Dossier versEntite(SinistreEvenement e) {
        DeclarationSinistre d = e.declaration();
        return Dossier.builder()
                .id(e.sinistreId())
                .numero(e.numero())
                .numeroContrat(e.numeroContrat())
                .nomAssure(e.nomAssure())
                .type(e.type())
                .dateSurvenance(d.dateSurvenance())
                .declareLe(d.declareLe())
                .lieu(d.lieu())
                .description(d.description())
                .montantEstime(d.montantEstime())
                .franchise(d.franchise())
                .garantieAcquise(e.garantieAcquise())
                .horsDelai(d.horsDelai())
                .analyse(d.analyse())
                .statut(StatutDossier.DECLARE)
                .build();
    }

    public DossierResumeDto versResumeDto(Dossier d) {
        return new DossierResumeDto(d.getId(), d.getNumero(), d.getNumeroContrat(), d.getNomAssure(), d.getType(),
                d.getDateSurvenance(), d.getDeclareLe(), d.getMontantEstime(), d.getMontantIndemnise(), d.getStatut(),
                d.isGarantieAcquise(), d.isHorsDelai());
    }

    public DossierDetailDto versDetailDto(Dossier d) {
        return new DossierDetailDto(versResumeDto(d), d.getLieu(), d.getDescription(), d.getAnalyse(), d.getFranchise(),
                d.getMontantExpertise(), d.getVetuste(), d.getStatut().suivants(),
                d.getEtapes().stream().map(DossierMapper::versEtapeDto).toList());
    }

    public IndicateurDossierDto versIndicateur(DossierRepository.Repartition r) {
        return new IndicateurDossierDto(r.getStatut(), r.getNombre(), r.getIndemnites());
    }

    public DecisionEvenement versEvenement(Dossier d, String gestionnaire, String commentaire) {
        return new DecisionEvenement(d.getId(), d.getNumero(), d.getStatut().name(), gestionnaire, commentaire,
                d.getMontantExpertise(), d.getVetuste(), d.getMontantIndemnise());
    }

    private static EtapeDossierDto versEtapeDto(EtapeDossier e) {
        return new EtapeDossierDto(e.getStatut(), e.getDate(), e.getAuteur(), e.getCommentaire());
    }
}
