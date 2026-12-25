package fr.novaria.iard.quittance.service;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.quittance.dto.AjoutContratsDto;
import fr.novaria.iard.quittance.mapper.ContratAFacturerMapper;
import fr.novaria.iard.quittance.repository.ContratAFacturerRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Copie locale des contrats à facturer. */
@Service
@RequiredArgsConstructor
public class ContratAFacturerService {

    private final ContratAFacturerRepository contrats;
    private final ContratAFacturerMapper mapper;
    private final QuittanceService quittances;

    /** Un évènement plus ancien que l'état connu est ignoré. */
    @Transactional
    public void synchroniser(ContratEvenement contrat, Instant date) {
        boolean perime = contrats.findById(contrat.contratId())
                .filter(connu -> connu.getMajLe().isAfter(date)).isPresent();
        if (perime) {
            return;
        }
        contrats.save(mapper.versEntite(contrat, date));
        if (contrat.dateFin() != null) {
            quittances.annulerApresFin(contrat.contratId(), contrat.dateFin(), "RENONCIATION".equals(contrat.motif()));
        }
    }

    @Transactional
    public AjoutContratsDto ajouterContratsFictifs(int nombre) {
        return new AjoutContratsDto(contrats.ajouterContratsFictifs(nombre));
    }
}
