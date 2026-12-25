package fr.novaria.iard.quittance.mapper;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class ContratAFacturerMapper {

    public ContratAFacturer versEntite(ContratEvenement e, Instant date) {
        return ContratAFacturer.builder()
                .id(e.contratId())
                .numero(e.numero())
                .assureId(e.assureId())
                .nomAssure(e.nomAssure())
                .fractionnement(e.fractionnement())
                .montantEcheance(e.montantEcheance())
                .dateEffet(e.dateEffet())
                .dateFin(e.dateFin())
                .actif(!"RESILIE".equals(e.statut()))
                .charge(false)
                .majLe(date)
                .build();
    }
}
