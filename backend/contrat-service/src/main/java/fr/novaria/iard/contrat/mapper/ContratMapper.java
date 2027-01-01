package fr.novaria.iard.contrat.mapper;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.contrat.dto.ContratDto;
import fr.novaria.iard.contrat.dto.DroitsContratDto;
import fr.novaria.iard.contrat.dto.IndicateurContratDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.repository.ContratRepository;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ContratMapper {

    public Contrat versEntite(UUID id, String numero, DemandeContratDto s, String assureId, String nomAssure,
                              Instant creeLe) {
        return Contrat.builder()
                .id(id)
                .numero(numero)
                .devisId(s.devisId())
                .assureId(assureId)
                .nomAssure(nomAssure)
                .produit(Produit.valueOf(s.produit()))
                .formule(s.formule())
                .libelleFormule(s.libelleFormule())
                .garanties(String.join(",", s.garanties()))
                .fractionnement(Fractionnement.valueOf(s.fractionnement()))
                .objetAssure(s.objetAssure())
                .primeTtc(s.primeTtc())
                .montantEcheance(s.montantEcheance())
                .franchise(s.franchise())
                .ibanFin(s.ibanFin())
                .dateEffet(s.dateEffet())
                .statut(StatutContrat.EN_ATTENTE_SIGNATURE)
                .creeLe(creeLe)
                .build();
    }

    public ContratDto versDto(Contrat c, DroitsContratDto droits, boolean signatureYousign) {
        return new ContratDto(c.getId(), c.getNumero(), c.getAssureId(), c.getNomAssure(), c.getProduit(),
                c.getFormule(), c.getLibelleFormule(), c.getFractionnement(), c.getObjetAssure(),
                garanties(c), c.getPrimeTtc(), c.getMontantEcheance(), c.getFranchise(),
                c.getIbanFin(), c.getDateEffet(), c.getDateFin(), c.getSuspenduDepuis(), c.getStatut(),
                c.getMotifFin(), c.getSigneLe(), c.getEmpreinteSignature(), droits.finRenonciation(),
                droits.renonciationPossible(), droits.resiliationPossible(), droits.resiliablePartirDu(),
                signatureYousign, c.isSigneParYousign(), droits.modificationPossible());
    }

    public ContratEvenement versEvenement(Contrat c) {
        return new ContratEvenement(
                c.getId(), c.getNumero(), c.getAssureId(), c.getNomAssure(), c.getProduit().name(),
                c.getFormule(), c.getObjetAssure(),
                garanties(c),
                c.getFranchise(), c.getFractionnement().name(), c.getMontantEcheance(), c.getDateEffet(),
                c.getDateFin(), c.getSuspenduDepuis(), c.getStatut().name(),
                c.getMotifFin() == null ? null : c.getMotifFin().name());
    }

    public IndicateurContratDto versIndicateur(ContratRepository.Repartition r) {
        return new IndicateurContratDto(r.getProduit(), r.getStatut(), r.getNombre(), r.getPrimes());
    }

    private static Set<String> garanties(Contrat c) {
        return new LinkedHashSet<>(List.of(c.getGaranties().split(",")));
    }
}
