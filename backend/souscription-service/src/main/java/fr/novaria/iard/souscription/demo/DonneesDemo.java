package fr.novaria.iard.souscription.demo;

import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.RisqueAutoDto;
import fr.novaria.iard.souscription.dto.RisqueHabitationDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Occupation;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.enums.TypeLogement;
import fr.novaria.iard.souscription.mapper.DevisMapper;
import fr.novaria.iard.souscription.repository.DevisRepository;
import fr.novaria.iard.souscription.service.DevisService;
import fr.novaria.iard.souscription.service.TarificationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Devis fictifs à l'origine des contrats de démonstration de contrat-service : mêmes identifiants, même ordre.
 * Les identifiants d'assurés viennent du realm Keycloak.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.demo", havingValue = "true")
public class DonneesDemo implements ApplicationRunner {

    private static final String CLAIRE = "a1000000-0000-4000-8000-000000000001";
    private static final String KARIM = "a1000000-0000-4000-8000-000000000002";

    private final DevisRepository devis;
    private final TarificationService tarification;
    private final DevisMapper mapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (devis.count() > 0) {
            return;
        }
        LocalDate jour = LocalDate.now();
        creer(1, CLAIRE, auto(Formule.TOUS_RISQUES, "Peugeot 308 - GA-412-KL", 6, "22000", "69003",
                jour.minusYears(38), jour.minusYears(18), "0.50"), jour.minusMonths(14));
        creer(2, CLAIRE, habitation(Formule.CONFORT, TypeLogement.APPARTEMENT, 68, "69003"), jour.minusDays(5));
        creer(3, KARIM, auto(Formule.TIERS, "Renault Clio - FD-908-RT", 5, "7500", "59000",
                jour.minusYears(22), jour.minusMonths(20), "1.00"), jour.minusMonths(4));
        creer(4, KARIM, habitation(Formule.ESSENTIEL, TypeLogement.APPARTEMENT, 31, "59000"), jour.minusMonths(8));
        creer(5, KARIM, auto(Formule.TIERS, "Fiat Punto - BX-117-QS", 4, "2800", "59000",
                jour.minusYears(22), jour.minusMonths(20), "1.00"), jour.minusMonths(18));
    }

    private void creer(int rang, String assureId, DemandeTarifDto demande, LocalDate signature) {
        Devis d = mapper.versEntite("DEV-DEMO-%03d".formatted(rang), assureId, demande, tarification.calculer(demande),
                signature, signature.plusDays(DevisService.VALIDITE_JOURS));
        d.setId(UUID.fromString("d0000000-0000-4000-8000-00000000000" + rang));
        d.setContratId(UUID.fromString("c0000000-0000-4000-8000-00000000000" + rang));
        devis.save(d);
    }

    private static DemandeTarifDto auto(Formule formule, String vehicule, int chevaux, String valeur, String codePostal,
                                     LocalDate naissance, LocalDate permis, String crm) {
        return new DemandeTarifDto(Produit.AUTO, formule, Fractionnement.MENSUEL, new RisqueAutoDto(vehicule, chevaux,
                new BigDecimal(valeur), codePostal, naissance, permis, new BigDecimal(crm), 0, false), null);
    }

    private static DemandeTarifDto habitation(Formule formule, TypeLogement type, int surface, String codePostal) {
        return new DemandeTarifDto(Produit.HABITATION, formule, Fractionnement.TRIMESTRIEL, null, new RisqueHabitationDto(
                type, Occupation.LOCATAIRE, surface, codePostal, new BigDecimal("12000"), false, 0, false));
    }
}
