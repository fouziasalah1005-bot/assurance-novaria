package fr.novaria.iard.contrat.mapper;

import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.contrat.dto.AvenantDto;
import fr.novaria.iard.contrat.entity.Avenant;
import fr.novaria.iard.contrat.entity.Contrat;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class AvenantMapper {

    /** À appeler avant de modifier le contrat : ses valeurs actuelles deviennent les « anciennes ». */
    public Avenant versEntite(Contrat c, DemandeAvenantDto d, int rang, LocalDate dateEffet, Instant creeLe) {
        return Avenant.builder()
                .id(d.avenantId())
                .contratId(c.getId())
                .rang(rang)
                .dateEffet(dateEffet)
                .ancienneFormule(c.getLibelleFormule())
                .nouvelleFormule(d.libelleFormule())
                .ancienObjet(c.getObjetAssure())
                .nouvelObjet(d.objetAssure())
                .anciennePrime(c.getPrimeTtc())
                .nouvellePrime(d.primeTtc())
                .ancienneEcheance(c.getMontantEcheance())
                .nouvelleEcheance(d.montantEcheance())
                .creeLe(creeLe)
                .build();
    }

    public void appliquer(DemandeAvenantDto d, Contrat c) {
        c.setFormule(d.formule());
        c.setLibelleFormule(d.libelleFormule());
        c.setGaranties(String.join(",", d.garanties()));
        c.setFranchise(d.franchise());
        c.setObjetAssure(d.objetAssure());
        c.setPrimeTtc(d.primeTtc());
        c.setMontantEcheance(d.montantEcheance());
    }

    public AvenantDto versDto(Avenant a, String numeroContrat) {
        return new AvenantDto(numero(a, numeroContrat), a.getDateEffet(), a.getCreeLe(), a.getAncienneFormule(),
                a.getNouvelleFormule(), a.getAncienObjet(), a.getNouvelObjet(), a.getAnciennePrime(),
                a.getNouvellePrime(), a.getAncienneEcheance(), a.getNouvelleEcheance());
    }

    public AvenantCreeDto versCreeDto(Avenant a, String numeroContrat) {
        return new AvenantCreeDto(numero(a, numeroContrat), a.getDateEffet());
    }

    private static String numero(Avenant a, String numeroContrat) {
        return numeroContrat + "-A" + a.getRang();
    }
}
