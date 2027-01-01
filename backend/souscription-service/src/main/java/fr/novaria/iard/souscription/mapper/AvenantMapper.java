package fr.novaria.iard.souscription.mapper;

import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.ModificationContratDto;
import fr.novaria.iard.souscription.dto.RisqueAutoDto;
import fr.novaria.iard.souscription.dto.RisqueHabitationDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AvenantMapper {

    /** Déclarations actuelles, avec seulement les champs modifiés. */
    public DemandeTarifDto fusionner(DemandeTarifDto actuelle, ModificationContratDto m) {
        return new DemandeTarifDto(actuelle.produit(), m.formule(), actuelle.fractionnement(),
                actuelle.auto() == null ? null : fusionner(actuelle.auto(), m),
                actuelle.habitation() == null ? null : fusionner(actuelle.habitation(), m));
    }

    private static RisqueAutoDto fusionner(RisqueAutoDto r, ModificationContratDto m) {
        return new RisqueAutoDto(ou(m.vehicule(), r.vehicule()).trim(), ou(m.puissanceFiscale(), r.puissanceFiscale()),
                ou(m.valeur(), r.valeur()), ou(m.codePostal(), r.codePostal()), r.dateNaissance(), r.datePermis(),
                r.bonusMalus(), r.sinistresResponsables(), r.resiliePourNonPaiement());
    }

    private static RisqueHabitationDto fusionner(RisqueHabitationDto r, ModificationContratDto m) {
        return new RisqueHabitationDto(ou(m.typeLogement(), r.typeLogement()), r.occupation(),
                ou(m.surface(), r.surface()), ou(m.codePostal(), r.codePostal()),
                ou(m.capitalMobilier(), r.capitalMobilier()), r.alarme(), r.sinistres(), r.resiliePourNonPaiement());
    }

    private static <T> T ou(T nouvelle, T actuelle) {
        return nouvelle == null ? actuelle : nouvelle;
    }

    public DemandeAvenantDto versDemandeAvenant(UUID avenantId, DemandeTarifDto demande, TarifDto tarif) {
        return new DemandeAvenantDto(avenantId, demande.formule().name(), demande.formule().getLibelle(),
                tarif.garanties().stream().map(Enum::name).collect(Collectors.toCollection(LinkedHashSet::new)),
                tarif.franchise(), DevisMapper.objetAssure(demande), tarif.primeTtc(), tarif.montantEcheance());
    }
}
