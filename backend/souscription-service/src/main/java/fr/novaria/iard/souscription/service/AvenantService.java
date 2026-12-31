package fr.novaria.iard.souscription.service;

import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.client.ContratClient;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.ModificationContratDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.entity.RisqueContrat;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import fr.novaria.iard.souscription.mapper.AvenantMapper;
import fr.novaria.iard.souscription.mapper.DevisMapper;
import fr.novaria.iard.souscription.repository.DevisRepository;
import fr.novaria.iard.souscription.repository.RisqueContratRepository;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Avenant : recalcule le prix avec les nouvelles déclarations, puis fait modifier le contrat par contrat-service. */
@Service
@RequiredArgsConstructor
public class AvenantService {

    private final RisqueContratRepository risques;
    private final DevisRepository devis;
    private final TarificationService tarification;
    private final AvenantMapper mapper;
    private final DevisMapper devisMapper;
    private final ContratClient contrats;

    /** Déclarations actuelles, pour préremplir le formulaire. */
    @Transactional(readOnly = true)
    public DemandeTarifDto declarations(UUID contratId, Utilisateur assure) {
        return devisMapper.lire(charger(contratId, assure).getDemande());
    }

    @Transactional(readOnly = true)
    public TarifDto simuler(UUID contratId, ModificationContratDto modification, Utilisateur assure) {
        return tarification.calculer(modifier(declarations(contratId, assure), modification));
    }

    @Transactional
    public AvenantCreeDto creer(UUID contratId, ModificationContratDto modification, Utilisateur assure) {
        RisqueContrat risque = charger(contratId, assure);
        DemandeTarifDto actuelle = devisMapper.lire(risque.getDemande());
        DemandeTarifDto nouvelle = modifier(actuelle, modification);
        if (nouvelle.equals(actuelle)) {
            throw new SouscriptionRefuseeException("AUCUN_CHANGEMENT", "Vous n'avez rien modifié.");
        }
        // Le prix affiché à l'assuré n'est pas repris : il est recalculé ici
        TarifDto tarif = tarification.calculer(nouvelle);
        String demande = devisMapper.ecrire(nouvelle);
        UUID avenantId = identifiant(contratId, risque.getAvenants() + 1, demande);
        risque.setDemande(demande);
        risque.setAvenants(risque.getAvenants() + 1);
        risques.save(risque);
        // Si contrat-service refuse ou ne répond pas, la transaction est annulée : rien ne change ici non plus
        return contrats.modifier(contratId, mapper.versDemandeAvenant(avenantId, nouvelle, tarif), assure);
    }

    /** Dernier avenant, sinon le devis d'origine. */
    private RisqueContrat charger(UUID contratId, Utilisateur assure) {
        return risques.findById(contratId)
                .or(() -> devis.findByContratId(contratId).map(d -> RisqueContrat.builder().contratId(contratId)
                        .assureId(d.getAssureId()).demande(d.getDemande()).build()))
                .filter(r -> r.getAssureId().equals(assure.id()))
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat", contratId));
    }

    private DemandeTarifDto modifier(DemandeTarifDto actuelle, ModificationContratDto modification) {
        if (modification.formule().getProduit() != actuelle.produit()) {
            throw new SouscriptionRefuseeException("FORMULE_INCOMPATIBLE",
                    "Cette formule ne correspond pas au produit du contrat.");
        }
        return mapper.fusionner(actuelle, modification);
    }

    /** Toujours le même pour une même demande renvoyée : contrat-service reconnaît le doublon. */
    private static UUID identifiant(UUID contratId, int rang, String demande) {
        return UUID.nameUUIDFromBytes((contratId + "/" + rang + "/" + demande).getBytes(StandardCharsets.UTF_8));
    }
}
