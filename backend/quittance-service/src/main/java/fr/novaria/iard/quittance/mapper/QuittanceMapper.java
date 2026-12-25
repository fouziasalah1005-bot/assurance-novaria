package fr.novaria.iard.quittance.mapper;

import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.quittance.dto.IndicateurQuittanceDto;
import fr.novaria.iard.quittance.dto.QuittanceDto;
import fr.novaria.iard.quittance.entity.AppelCotisation;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class QuittanceMapper {

    public Quittance versEntite(ContratAFacturer contrat, LocalDate debut, LocalDate fin) {
        return Quittance.builder()
                .id(UUID.randomUUID())
                .numero("QUI-%s-%tY%<tm".formatted(contrat.getNumero().replace("CTR-", ""), debut))
                .contratId(contrat.getId())
                .numeroContrat(contrat.getNumero())
                .assureId(contrat.getAssureId())
                .nomAssure(contrat.getNomAssure())
                .periodeDebut(debut)
                .periodeFin(fin)
                .dateEcheance(debut)
                .montant(contrat.getMontantEcheance())
                .statut(StatutQuittance.EMISE)
                .charge(contrat.isCharge())
                .build();
    }

    public AppelCotisation versAppel(Quittance q, LocalDate aPayerAvant, Instant genereLe) {
        return AppelCotisation.builder()
                .quittanceId(q.getId())
                .objet("Appel de cotisation " + q.getNumero())
                .montant(q.getMontant())
                .aPayerAvant(aPayerAvant)
                .genereLe(genereLe)
                .build();
    }

    public QuittanceDto versDto(Quittance q) {
        return new QuittanceDto(q.getId(), q.getNumero(), q.getContratId(), q.getNumeroContrat(), q.getNomAssure(),
                q.getPeriodeDebut(), q.getPeriodeFin(), q.getDateEcheance(), q.getMontant(), q.getStatut(),
                q.getMiseEnDemeureLe(), q.getSuspendueLe(), q.getPayeeLe());
    }

    public IndicateurQuittanceDto versIndicateur(QuittanceRepository.Repartition r) {
        return new IndicateurQuittanceDto(r.getStatut(), r.getNombre(), r.getMontant());
    }

    public QuittanceEvenement versEvenement(Quittance q, LocalDate dateTraitement) {
        return new QuittanceEvenement(q.getId(), q.getNumero(), q.getContratId(), q.getNumeroContrat(),
                q.getAssureId(), q.getNomAssure(), q.getMontant(), q.getDateEcheance(), q.getStatut().name(),
                dateTraitement);
    }
}
