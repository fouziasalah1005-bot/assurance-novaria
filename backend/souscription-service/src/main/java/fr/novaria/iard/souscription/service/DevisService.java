package fr.novaria.iard.souscription.service;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.DevisDetailDto;
import fr.novaria.iard.souscription.dto.DevisDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.enums.StatutDevis;
import fr.novaria.iard.souscription.exception.DevisIndisponibleException;
import fr.novaria.iard.souscription.mapper.DevisMapper;
import fr.novaria.iard.souscription.repository.DevisRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DevisService {

    public static final int VALIDITE_JOURS = 30;

    private final DevisRepository devis;
    private final TarificationService tarification;
    private final DevisMapper mapper;
    private final Clock horloge;

    /** Le prix est toujours recalculé côté serveur. */
    @Transactional
    public DevisDto creer(DemandeTarifDto demande, Utilisateur assure) {
        LocalDate jour = LocalDate.now(horloge);
        String reference = "DEV-%d-%05d".formatted(jour.getYear(), devis.prochainNumero());
        Devis cree = devis.save(mapper.versEntite(reference, assure.id(), demande, tarification.calculer(demande),
                jour, jour.plusDays(VALIDITE_JOURS)));
        return mapper.versDto(cree, statut(cree, jour));
    }

    @Transactional(readOnly = true)
    public List<DevisDto> lister(Utilisateur assure) {
        LocalDate jour = LocalDate.now(horloge);
        return devis.findTop20ByAssureIdOrderByCreeLeDescReferenceDesc(assure.id()).stream()
                .map(d -> mapper.versDto(d, statut(d, jour))).toList();
    }

    @Transactional(readOnly = true)
    public DevisDetailDto consulter(UUID id, Utilisateur utilisateur) {
        Devis trouve = devis.findById(id)
                .filter(d -> utilisateur.peutConsulter(d.getAssureId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Devis", id));
        return mapper.versDetailDto(trouve, statut(trouve, LocalDate.now(horloge)));
    }

    /** Un devis engage l'assureur 30 jours et ne peut donner lieu qu'à un seul contrat. */
    @Transactional
    public Devis utiliser(UUID id, Utilisateur assure) {
        Devis source = devis.verrouiller(id)
                .filter(d -> d.getAssureId().equals(assure.id()))
                .orElseThrow(() -> new RessourceIntrouvableException("Devis", id));
        switch (statut(source, LocalDate.now(horloge))) {
            case TRANSFORME -> throw new DevisIndisponibleException("DEVIS_DEJA_UTILISE",
                    "Ce devis a déjà donné lieu à un contrat.");
            case EXPIRE -> throw new DevisIndisponibleException("DEVIS_EXPIRE",
                    "Ce devis a expiré : refaites une simulation pour obtenir un prix à jour.");
            case VALIDE -> { /* rattaché au contrat dès que celui-ci est créé */ }
        }
        return source;
    }

    private static StatutDevis statut(Devis devis, LocalDate jour) {
        if (devis.getContratId() != null) {
            return StatutDevis.TRANSFORME;
        }
        return jour.isAfter(devis.getExpireLe()) ? StatutDevis.EXPIRE : StatutDevis.VALIDE;
    }
}
