package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.service.Pagination;
import fr.novaria.iard.sinistre.dto.DemandeAvancementDto;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.dto.IndicateurSinistreDto;
import fr.novaria.iard.sinistre.dto.SinistreDetailDto;
import fr.novaria.iard.sinistre.dto.SinistreResumeDto;
import fr.novaria.iard.sinistre.dto.TypeSinistreDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.mapper.SinistreMapper;
import fr.novaria.iard.sinistre.repository.ContratProjeteRepository;
import fr.novaria.iard.sinistre.repository.SinistreRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cas d'usage du sinistre : charge les données, applique les règles, publie l'évènement. */
@Service
@RequiredArgsConstructor
public class SinistreService {

    private final SinistreRepository sinistres;
    private final ContratProjeteRepository contrats;
    private final InstructionService instruction;
    private final SinistreMapper mapper;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    public List<TypeSinistreDto> types() {
        return Arrays.stream(TypeSinistre.values()).map(mapper::versTypeDto).toList();
    }

    @Transactional(readOnly = true)
    public Page<SinistreResumeDto> rechercher(StatutSinistre statut, String texte, int page, int taille,
                                              Utilisateur utilisateur) {
        return sinistres.rechercher(utilisateur.gestionnaire() ? null : utilisateur.id(), statut,
                texte.trim().toLowerCase(),
                Pagination.de(page, taille, Sort.by("declareLe", "numero").descending())).map(mapper::versResumeDto);
    }

    @Transactional(readOnly = true)
    public List<IndicateurSinistreDto> indicateurs() {
        return sinistres.repartition().stream().map(mapper::versIndicateur).toList();
    }

    @Transactional(readOnly = true)
    public SinistreDetailDto consulter(UUID id, Utilisateur utilisateur) {
        return mapper.versDetailDto(charger(id, utilisateur));
    }

    @Transactional
    public SinistreDetailDto declarer(DemandeDeclarationDto demande, Utilisateur assure) {
        ContratProjete contrat = contrats.findById(demande.contratId())
                .filter(c -> c.getAssureId().equals(assure.id()))
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat", demande.contratId()));
        LocalDate jour = LocalDate.now(horloge);
        String numero = "SIN-%d-%05d".formatted(jour.getYear(), sinistres.prochainNumero());
        Sinistre sinistre = sinistres.save(instruction.ouvrir(numero, contrat, demande, jour, horloge.instant()));
        publier("SINISTRE_DECLARE", sinistre, "");
        return mapper.versDetailDto(sinistre);
    }

    @Transactional
    public SinistreDetailDto avancer(UUID id, DemandeAvancementDto demande, Utilisateur gestionnaire) {
        Sinistre sinistre = charger(id, gestionnaire);
        String commentaire = demande.commentaire() == null ? "" : demande.commentaire().trim();
        instruction.avancer(sinistre, demande.statut(), commentaire, demande.montantExpertise(), demande.vetuste(),
                gestionnaire.nom(), horloge.instant());
        publier("SINISTRE_" + demande.statut().name(), sinistre, commentaire);
        return mapper.versDetailDto(sinistre);
    }

    public void publier(String type, Sinistre sinistre, String commentaire) {
        publicateur.publier(Topics.SINISTRES, type, sinistre.getId().toString(),
                mapper.versEvenement(sinistre, commentaire));
    }

    private Sinistre charger(UUID id, Utilisateur utilisateur) {
        return sinistres.findById(id)
                .filter(s -> utilisateur.peutConsulter(s.getAssureId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Sinistre", id));
    }
}
