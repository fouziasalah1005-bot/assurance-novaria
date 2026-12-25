package fr.novaria.iard.sinistre.mapper;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class ContratProjeteMapper {

    public ContratProjete versEntite(ContratEvenement e, Instant date) {
        ContratProjete contrat = ContratProjete.builder().id(e.contratId()).build();
        mettreAJour(contrat, e, date);
        return contrat;
    }

    public void mettreAJour(ContratProjete contrat, ContratEvenement e, Instant date) {
        contrat.setNumero(e.numero());
        contrat.setAssureId(e.assureId());
        contrat.setNomAssure(e.nomAssure());
        contrat.setProduit(e.produit());
        contrat.setGaranties(String.join(",", e.garanties()));
        contrat.setFranchise(e.franchise());
        contrat.setDateEffet(e.dateEffet());
        contrat.setDateFin(e.dateFin());
        contrat.setSuspenduDepuis(e.suspenduDepuis());
        contrat.setMajLe(date);
    }
}
