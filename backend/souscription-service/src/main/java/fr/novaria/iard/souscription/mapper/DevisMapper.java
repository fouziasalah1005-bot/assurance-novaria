package fr.novaria.iard.souscription.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.DevisDetailDto;
import fr.novaria.iard.souscription.dto.DevisDto;
import fr.novaria.iard.souscription.dto.RisqueHabitationDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.enums.StatutDevis;
import fr.novaria.iard.souscription.enums.TypeLogement;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DevisMapper {

    private final ObjectMapper json;

    public Devis versEntite(String reference, String assureId, DemandeTarifDto demande, TarifDto tarif,
                            LocalDate creeLe, LocalDate expireLe) {
        return Devis.builder()
                .id(UUID.randomUUID())
                .reference(reference)
                .assureId(assureId)
                .produit(demande.produit())
                .formule(demande.formule())
                .fractionnement(demande.fractionnement())
                .objetAssure(objetAssure(demande))
                .demande(ecrire(demande))
                .primeTtc(tarif.primeTtc())
                .montantEcheance(tarif.montantEcheance())
                .creeLe(creeLe)
                .expireLe(expireLe)
                .build();
    }

    public DevisDto versDto(Devis d, StatutDevis statut) {
        return new DevisDto(d.getId(), d.getReference(), d.getProduit(), d.getFormule(), d.getFractionnement(),
                d.getObjetAssure(), d.getPrimeTtc(), d.getMontantEcheance(), d.getExpireLe(), statut,
                d.getContratId());
    }

    public DevisDetailDto versDetailDto(Devis d, StatutDevis statut) {
        return new DevisDetailDto(versDto(d, statut), lire(d.getDemande()));
    }

    private static String objetAssure(DemandeTarifDto demande) {
        if (demande.produit() == Produit.AUTO) {
            return demande.auto().vehicule();
        }
        RisqueHabitationDto logement = demande.habitation();
        String type = logement.typeLogement() == TypeLogement.MAISON ? "Maison" : "Appartement";
        return "%s de %d m² (%s)".formatted(type, logement.surface(), logement.codePostal());
    }

    private String ecrire(DemandeTarifDto demande) {
        try {
            return json.writeValueAsString(demande);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Demande de tarif non sérialisable", e);
        }
    }

    private DemandeTarifDto lire(String demande) {
        try {
            return json.readValue(demande, DemandeTarifDto.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Demande de tarif illisible", e);
        }
    }
}
