package fr.novaria.iard.sinistre.service;

import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.service.Pagination;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.dto.IndicateurSinistreDto;
import fr.novaria.iard.sinistre.dto.SinistreDetailDto;
import fr.novaria.iard.sinistre.dto.SinistreResumeDto;
import fr.novaria.iard.sinistre.dto.TypeSinistreDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.EtapeSinistre;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.mapper.SinistreMapper;
import fr.novaria.iard.sinistre.repository.ContratProjeteRepository;
import fr.novaria.iard.sinistre.repository.SinistreRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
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
    private final DeclarationService declaration;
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
        Sinistre sinistre = sinistres.save(declaration.ouvrir(numero, contrat, demande, jour, horloge.instant()));
        publierDeclaration(sinistre);
        return mapper.versDetailDto(sinistre);
    }

    /**
     * Décision prise dans Indemnia, l'application de gestion des sinistres : met à jour le dossier que l'assuré suit.
     * Kafka peut livrer deux fois le même message : une étape déjà enregistrée est ignorée.
     */
    @Transactional
    public void appliquer(DecisionEvenement decision, Instant date) {
        Sinistre sinistre = sinistres.findById(decision.sinistreId())
                .orElseThrow(() -> new RessourceIntrouvableException("Sinistre", decision.sinistreId()));
        StatutSinistre statut = StatutSinistre.valueOf(decision.statut());
        if (sinistre.getEtapes().stream().anyMatch(e -> e.getStatut() == statut)) {
            return;
        }
        String commentaire = Objects.requireNonNullElse(decision.commentaire(), "");
        sinistre.setStatut(statut);
        sinistre.setMontantExpertise(decision.montantExpertise());
        sinistre.setVetuste(decision.vetuste());
        sinistre.setMontantIndemnise(decision.montantIndemnise());
        sinistre.getEtapes().add(new EtapeSinistre(statut, date, decision.gestionnaire(), commentaire));
        publier("SINISTRE_" + statut, sinistre, mapper.versEvenement(sinistre, commentaire));
    }

    public void publierDeclaration(Sinistre sinistre) {
        publier("SINISTRE_DECLARE", sinistre, mapper.versDeclaration(sinistre));
    }

    private void publier(String type, Sinistre sinistre, SinistreEvenement evenement) {
        publicateur.publier(Topics.SINISTRES, type, sinistre.getId().toString(), evenement);
    }

    private Sinistre charger(UUID id, Utilisateur utilisateur) {
        return sinistres.findById(id)
                .filter(s -> utilisateur.peutConsulter(s.getAssureId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Sinistre", id));
    }
}
