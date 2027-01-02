package fr.novaria.iard.sinistre.demo;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.mapper.ContratProjeteMapper;
import fr.novaria.iard.sinistre.repository.SinistreRepository;
import fr.novaria.iard.sinistre.service.DeclarationService;
import fr.novaria.iard.sinistre.service.SinistreService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Sinistres fictifs rattachés aux contrats de démonstration de contrat-service. Indemnia les reçoit par Kafka. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.demo", havingValue = "true")
public class DonneesDemo implements ApplicationRunner {

    private final SinistreRepository sinistres;
    private final SinistreService service;
    private final DeclarationService declaration;
    private final ContratProjeteMapper contratMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (sinistres.count() > 0) {
            return;
        }
        LocalDate jour = LocalDate.now();
        ContratProjete auto = contrat(1, "a1000000-0000-4000-8000-000000000001", "Claire Martin", jour.minusMonths(14),
                Set.of("BRIS_DE_GLACE", "DOMMAGES_TOUS_ACCIDENTS", "VOL"), 250);
        ContratProjete tiers = contrat(3, "a1000000-0000-4000-8000-000000000002", "Karim Haddad", jour.minusMonths(4),
                Set.of("RESPONSABILITE_CIVILE"), 0);

        Sinistre glace = sinistre(1, auto, TypeSinistre.BRIS_DE_GLACE, jour.minusDays(48), 1, "A7, Valence",
                "Impact de gravillon sur le pare-brise, fissure de 30 cm côté conducteur.", "640");

        Sinistre collision = sinistre(2, auto, TypeSinistre.COLLISION, jour.minusDays(6), 1, "Cours Lafayette, Lyon",
                "Choc arrière à un feu rouge, pare-chocs et hayon enfoncés. Constat amiable signé.", "2350");

        Sinistre vol = sinistre(3, tiers, TypeSinistre.VOL_VEHICULE, jour.minusDays(3), 1, "Rue Nationale, Lille",
                "Véhicule disparu dans la nuit, plainte déposée au commissariat le lendemain matin.", "7500");

        for (Sinistre s : new Sinistre[]{glace, collision, vol}) {
            service.publierDeclaration(sinistres.save(s));
        }
    }

    private Sinistre sinistre(int rang, ContratProjete contrat, TypeSinistre type, LocalDate survenance,
                                     int delai, String lieu, String description, String montant) {
        LocalDate jour = survenance.plusDays(delai);
        return declaration.ouvrir("SIN-%d-%05d".formatted(jour.getYear(), rang), contrat,
                new DemandeDeclarationDto(contrat.getId(), type, survenance, lieu, description, new BigDecimal(montant)),
                jour,
                Instant.now().minus(ChronoUnit.DAYS.between(jour, LocalDate.now()), ChronoUnit.DAYS));
    }

    private ContratProjete contrat(int rang, String assureId, String nom, LocalDate effet, Set<String> garanties,
                                          int franchise) {
        return contratMapper.versEntite(new ContratEvenement(UUID.fromString("c0000000-0000-4000-8000-00000000000" + rang),
                "CTR-%d-%05d".formatted(effet.getYear(), rang), assureId, nom, "AUTO", "", "", garanties,
                BigDecimal.valueOf(franchise), "MENSUEL", BigDecimal.ONE, effet, null, null, "ACTIF", null),
                Instant.now());
    }
}
