package fr.novaria.iard.contrat.service;

import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.service.Pagination;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.ContratDto;
import fr.novaria.iard.contrat.dto.IndicateurContratDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.mapper.ContratMapper;
import fr.novaria.iard.contrat.repository.ContratRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cas d'usage du contrat : charge les données, applique les règles, publie l'évènement. */
@Service
@RequiredArgsConstructor
public class ContratService {

    private final ContratRepository contrats;
    private final SignatureService signature;
    private final YousignProprietes yousign;
    private final CycleVieContratService cycleVie;
    private final ContratMapper mapper;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    /** Un assuré ne voit que ses contrats, un gestionnaire voit tout le portefeuille. */
    @Transactional(readOnly = true)
    public Page<ContratDto> rechercher(StatutContrat statut, Produit produit, String texte, int page, int taille,
                                       Utilisateur utilisateur) {
        return contrats.rechercher(utilisateur.gestionnaire() ? null : utilisateur.id(), statut, produit,
                texte.trim().toLowerCase(), Pagination.de(page, taille, Sort.by("creeLe").descending()))
                .map(this::versDto);
    }

    @Transactional(readOnly = true)
    public List<IndicateurContratDto> indicateurs() {
        return contrats.repartition().stream().map(mapper::versIndicateur).toList();
    }

    @Transactional(readOnly = true)
    public ContratDto consulter(UUID id, Utilisateur utilisateur) {
        return versDto(charger(id, utilisateur));
    }

    /** Appelé par souscription-service. Un devis ne donne qu'un contrat : un second appel renvoie le premier. */
    @Transactional
    public ContratCreeDto creer(DemandeContratDto demande, Utilisateur assure) {
        Contrat contrat = contrats.findByDevisId(demande.devisId()).orElseGet(() -> enregistrer(demande, assure));
        return new ContratCreeDto(contrat.getId(), contrat.getNumero());
    }

    private Contrat enregistrer(DemandeContratDto demande, Utilisateur assure) {
        String numero = "CTR-%d-%05d".formatted(LocalDate.now(horloge).getYear(), contrats.prochainNumero());
        Contrat contrat = contrats.save(mapper.versEntite(UUID.randomUUID(), numero, demande, assure.id(), assure.nom(),
                horloge.instant()));
        // Avec Yousign, le code vient du prestataire, quand l'assuré ouvre la page de signature
        if (!yousign.actif()) {
            signature.envoyerCode(contrat);
        }
        return contrat;
    }

    @Transactional
    public void renvoyerCode(UUID id, Utilisateur assure) {
        Contrat contrat = charger(id, assure);
        exigerSignatureParCode();
        signature.envoyerCode(contrat);
    }

    @Transactional(noRollbackFor = RegleMetierException.class)
    public ContratDto signer(UUID id, String code, Utilisateur assure) {
        Contrat contrat = charger(id, assure);
        exigerSignatureParCode();
        signature.signer(contrat, code);
        publier("CONTRAT_SOUSCRIT", contrat);
        return versDto(contrat);
    }

    /** Signature confirmée par Yousign. Un contrat déjà signé reste inchangé. */
    @Transactional
    public void activerApresSignature(UUID id, String empreinte, Instant signeLe) {
        contrats.findById(id).filter(c -> c.getStatut() == StatutContrat.EN_ATTENTE_SIGNATURE).ifPresent(contrat -> {
            cycleVie.activer(contrat, signeLe, empreinte);
            contrat.setSigneParYousign(true);
            publier("CONTRAT_SOUSCRIT", contrat);
        });
    }

    /** Sinon, le code de l'application permettrait de contourner Yousign. */
    private void exigerSignatureParCode() {
        if (yousign.actif()) {
            throw new ActionContratImpossibleException("SIGNATURE_YOUSIGN", "Ce contrat se signe avec Yousign.");
        }
    }

    @Transactional
    public ContratDto renoncer(UUID id, Utilisateur assure) {
        Contrat contrat = charger(id, assure);
        cycleVie.renoncer(contrat, LocalDate.now(horloge));
        publier("CONTRAT_RESILIE", contrat);
        return versDto(contrat);
    }

    /** Assuré : après un an, avec un mois de préavis. Gestionnaire : effet immédiat. */
    @Transactional
    public ContratDto resilier(UUID id, Utilisateur utilisateur) {
        Contrat contrat = charger(id, utilisateur);
        LocalDate jour = LocalDate.now(horloge);
        if (utilisateur.gestionnaire()) {
            cycleVie.resilierParAssureur(contrat, MotifFin.DECISION_ASSUREUR, jour);
        } else {
            cycleVie.resilierSurDemande(contrat, jour);
        }
        publier("CONTRAT_RESILIE", contrat);
        return versDto(contrat);
    }

    /** Réaction aux évènements du quittancement (procédure d'impayé). */
    @Transactional
    public void appliquerQuittance(String type, QuittanceEvenement evenement) {
        contrats.findById(evenement.contratId()).ifPresent(contrat -> {
            StatutContrat avant = contrat.getStatut();
            switch (type) {
                case "GARANTIES_SUSPENDUES" -> cycleVie.suspendre(contrat, evenement.dateTraitement());
                case "IMPAYES_REGULARISES" -> cycleVie.reactiver(contrat);
                case "RESILIATION_IMPAYE" -> {
                    if (avant == StatutContrat.SUSPENDU) {
                        cycleVie.resilierParAssureur(contrat, MotifFin.NON_PAIEMENT, evenement.dateTraitement());
                    }
                }
                default -> { /* les autres évènements ne modifient pas le contrat */ }
            }
            if (contrat.getStatut() != avant) {
                publier(switch (contrat.getStatut()) {
                    case SUSPENDU -> "CONTRAT_SUSPENDU";
                    case RESILIE -> "CONTRAT_RESILIE";
                    default -> "CONTRAT_REACTIVE";
                }, contrat);
            }
        });
    }

    @Transactional
    public void cloturerContratsEchus() {
        LocalDate jour = LocalDate.now(horloge);
        contrats.aCloturer(jour).forEach(contrat -> {
            if (cycleVie.cloturerSiEchu(contrat, jour)) {
                publier("CONTRAT_CLOTURE", contrat);
            }
        });
    }

    public void publier(String type, Contrat contrat) {
        publicateur.publier(Topics.CONTRATS, type, contrat.getId().toString(), mapper.versEvenement(contrat));
    }

    /** Un dossier d'autrui est « introuvable » : on ne révèle pas son existence. */
    Contrat charger(UUID id, Utilisateur utilisateur) {
        return contrats.findById(id)
                .filter(c -> utilisateur.peutConsulter(c.getAssureId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat", id));
    }

    private ContratDto versDto(Contrat contrat) {
        return mapper.versDto(contrat, cycleVie.droits(contrat, LocalDate.now(horloge)), yousign.actif());
    }
}
