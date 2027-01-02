package fr.novaria.iard.indemnia.service;

import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.service.Pagination;
import fr.novaria.iard.indemnia.dto.DemandeDecisionDto;
import fr.novaria.iard.indemnia.dto.DossierDetailDto;
import fr.novaria.iard.indemnia.dto.DossierResumeDto;
import fr.novaria.iard.indemnia.dto.IndicateurDossierDto;
import fr.novaria.iard.indemnia.entity.Dossier;
import fr.novaria.iard.indemnia.entity.EtapeDossier;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import fr.novaria.iard.indemnia.mapper.DossierMapper;
import fr.novaria.iard.indemnia.repository.DossierRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cas d'usage d'Indemnia : ouvrir un dossier reçu de Novaria, le consulter, décider et publier la réponse. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DossierService {

    private final DossierRepository dossiers;
    private final InstructionService instruction;
    private final DossierMapper mapper;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    /** Kafka peut livrer deux fois la même déclaration : le dossier n'est ouvert qu'une fois. */
    @Transactional
    public void ouvrir(SinistreEvenement sinistre, Instant date) {
        if (dossiers.existsById(sinistre.sinistreId())) {
            return;
        }
        if (sinistre.declaration() == null) {
            log.warn("Sinistre {} ignoré : déclaration antérieure à Indemnia, sans le détail des faits", sinistre.numero());
            return;
        }
        Dossier dossier = mapper.versEntite(sinistre);
        dossier.getEtapes().add(
                new EtapeDossier(dossier.getStatut(), date, dossier.getNomAssure(), "Déclaration reçue de Novaria"));
        dossiers.save(dossier);
    }

    @Transactional(readOnly = true)
    public Page<DossierResumeDto> rechercher(StatutDossier statut, String texte, int page, int taille) {
        return dossiers.rechercher(statut, texte.trim().toLowerCase(),
                Pagination.de(page, taille, Sort.by("declareLe", "numero").descending())).map(mapper::versResumeDto);
    }

    @Transactional(readOnly = true)
    public List<IndicateurDossierDto> indicateurs() {
        return dossiers.repartition().stream().map(mapper::versIndicateur).toList();
    }

    @Transactional(readOnly = true)
    public DossierDetailDto consulter(UUID id) {
        return mapper.versDetailDto(charger(id));
    }

    @Transactional
    public DossierDetailDto decider(UUID id, DemandeDecisionDto demande, Utilisateur gestionnaire) {
        Dossier dossier = charger(id);
        String commentaire = demande.commentaire() == null ? "" : demande.commentaire().trim();
        instruction.avancer(dossier, demande.statut(), commentaire, demande.montantExpertise(), demande.vetuste(),
                gestionnaire.nom(), horloge.instant());
        publicateur.publier(Topics.DECISIONS, "DOSSIER_" + dossier.getStatut(), id.toString(),
                mapper.versEvenement(dossier, gestionnaire.nom(), commentaire));
        return mapper.versDetailDto(dossier);
    }

    private Dossier charger(UUID id) {
        return dossiers.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Dossier", id));
    }
}
