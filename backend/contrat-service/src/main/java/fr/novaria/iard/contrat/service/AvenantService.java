package fr.novaria.iard.contrat.service;

import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.dto.AvenantDto;
import fr.novaria.iard.contrat.entity.Avenant;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.mapper.AvenantMapper;
import fr.novaria.iard.contrat.repository.AvenantRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Avenants : modification d'un contrat en cours, sans en créer un nouveau. */
@Service
@RequiredArgsConstructor
public class AvenantService {

    private final AvenantRepository avenants;
    private final ContratService contrats;
    private final CycleVieContratService cycleVie;
    private final AvenantMapper mapper;
    private final Clock horloge;

    @Transactional(readOnly = true)
    public List<AvenantDto> lister(UUID contratId, Utilisateur utilisateur) {
        String numero = contrats.charger(contratId, utilisateur).getNumero();
        return avenants.findByContratIdOrderByRangDesc(contratId).stream().map(a -> mapper.versDto(a, numero)).toList();
    }

    /** Appelé par souscription-service, qui a calculé le prix. Le même avenant reçu deux fois n'est appliqué qu'une fois. */
    @Transactional
    public AvenantCreeDto creer(UUID contratId, DemandeAvenantDto demande, Utilisateur assure) {
        Contrat contrat = contrats.charger(contratId, assure);
        Avenant avenant = avenants.findById(demande.avenantId()).orElseGet(() -> appliquer(contrat, demande));
        return mapper.versCreeDto(avenant, contrat.getNumero());
    }

    private Avenant appliquer(Contrat contrat, DemandeAvenantDto demande) {
        LocalDate dateEffet = cycleVie.dateEffetAvenant(contrat, LocalDate.now(horloge));
        Avenant avenant = avenants.save(mapper.versEntite(contrat, demande,
                avenants.countByContratId(contrat.getId()) + 1, dateEffet, horloge.instant()));
        mapper.appliquer(demande, contrat);
        contrats.publier("CONTRAT_MODIFIE", contrat);
        return avenant;
    }
}
