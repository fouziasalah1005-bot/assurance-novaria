package fr.novaria.iard.souscription.mapper;

import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.souscription.dto.SouscriptionDto;
import fr.novaria.iard.souscription.entity.Devis;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class SouscriptionMapper {

    public DemandeContratDto versDemandeContrat(Devis d, String ibanFin, LocalDate dateEffet) {
        return new DemandeContratDto(d.getId(), d.getProduit().name(), d.getFormule().name(), d.getFormule().getLibelle(),
                d.getFormule().getGaranties().stream().map(Enum::name).collect(Collectors.toCollection(LinkedHashSet::new)),
                d.getFormule().getFranchise(), d.getFractionnement().name(), d.getObjetAssure(), d.getPrimeTtc(),
                d.getMontantEcheance(), ibanFin, dateEffet);
    }

    public SouscriptionDto versDto(Devis d, ContratCreeDto contrat) {
        return new SouscriptionDto(contrat.id(), contrat.numero(), d.getReference());
    }
}
