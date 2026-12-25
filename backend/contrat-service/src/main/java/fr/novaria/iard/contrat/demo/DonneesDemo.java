package fr.novaria.iard.contrat.demo;

import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.mapper.ContratMapper;
import fr.novaria.iard.contrat.repository.ContratRepository;
import fr.novaria.iard.contrat.service.ContratService;
import fr.novaria.iard.contrat.service.CycleVieContratService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Portefeuille fictif créé au premier démarrage. Les identifiants d'assurés viennent du realm Keycloak,
 * ceux des devis correspondent aux données de démonstration de souscription-service.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.demo", havingValue = "true")
public class DonneesDemo implements ApplicationRunner {

    private static final String CLAIRE = "a1000000-0000-4000-8000-000000000001";
    private static final String KARIM = "a1000000-0000-4000-8000-000000000002";
    private static final String TIERS = "RESPONSABILITE_CIVILE,ASSISTANCE";
    private static final String TOUS_RISQUES = "RESPONSABILITE_CIVILE,BRIS_DE_GLACE,VOL,INCENDIE,"
            + "DOMMAGES_TOUS_ACCIDENTS,CATASTROPHE_NATURELLE,ASSISTANCE";
    private static final String ESSENTIEL = "RESPONSABILITE_CIVILE,INCENDIE,DEGAT_DES_EAUX,CATASTROPHE_NATURELLE";
    private static final String CONFORT = "RESPONSABILITE_CIVILE,VOL,INCENDIE,DEGAT_DES_EAUX,CATASTROPHE_NATURELLE";

    private final ContratRepository contrats;
    private final ContratService service;
    private final CycleVieContratService cycleVie;
    private final ContratMapper mapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (contrats.count() > 0) {
            return;
        }
        LocalDate jour = LocalDate.now();
        creer(1, CLAIRE, "Claire Martin", "AUTO", "TOUS_RISQUES", "Tous risques", TOUS_RISQUES, 250, "MENSUEL",
                "Peugeot 308 - GA-412-KL", "486.60", "40.55", jour.minusMonths(14));
        creer(2, CLAIRE, "Claire Martin", "HABITATION", "CONFORT", "Confort", CONFORT, 200, "TRIMESTRIEL",
                "Appartement de 68 m² (69003)", "240.92", "60.23", jour.minusDays(5));
        creer(3, KARIM, "Karim Haddad", "AUTO", "TIERS", "Au tiers", TIERS, 0, "MENSUEL",
                "Renault Clio - FD-908-RT", "564.96", "47.08", jour.minusMonths(4));
        creer(4, KARIM, "Karim Haddad", "HABITATION", "ESSENTIEL", "Essentiel", ESSENTIEL, 300, "TRIMESTRIEL",
                "Appartement de 31 m² (59000)", "128.68", "32.17", jour.minusMonths(8));
        Contrat ancien = creer(5, KARIM, "Karim Haddad", "AUTO", "TIERS", "Au tiers", TIERS, 0, "MENSUEL",
                "Fiat Punto - BX-117-QS", "564.96", "47.08", jour.minusMonths(18));
        cycleVie.resilierSurDemande(ancien, jour.minusMonths(5));
        cycleVie.cloturerSiEchu(ancien, jour);
        contrats.findAll().forEach(c ->
                service.publier(c.getDateFin() == null ? "CONTRAT_SOUSCRIT" : "CONTRAT_RESILIE", c));
    }

    private Contrat creer(int rang, String assureId, String nom, String produit, String formule, String libelle,
                          String garanties, int franchise, String fractionnement, String objet, String prime,
                          String echeance, LocalDate signature) {
        var instant = signature.atTime(10, 30).atZone(ZoneId.of("Europe/Paris")).toInstant();
        var souscription = new DemandeContratDto(
                UUID.fromString("d0000000-0000-4000-8000-00000000000" + rang),
                produit, formule, libelle, new LinkedHashSet<>(List.of(garanties.split(","))),
                BigDecimal.valueOf(franchise), fractionnement, objet, new BigDecimal(prime), new BigDecimal(echeance),
                "0189", signature);
        Contrat c = mapper.versEntite(UUID.fromString("c0000000-0000-4000-8000-00000000000" + rang),
                "CTR-%d-%05d".formatted(signature.getYear(), rang), souscription, assureId, nom, instant);
        cycleVie.activer(c, instant, "demonstration");
        return contrats.save(c);
    }
}
