package fr.novaria.iard.sinistre.demo;

import static fr.novaria.iard.sinistre.enums.StatutSinistre.*;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.mapper.ContratProjeteMapper;
import fr.novaria.iard.sinistre.repository.SinistreRepository;
import fr.novaria.iard.sinistre.service.InstructionService;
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

/** Sinistres fictifs rattachés aux contrats de démonstration de contrat-service. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.demo", havingValue = "true")
public class DonneesDemo implements ApplicationRunner {

    private static final String SOPHIE = "Sophie Renard";
    private final SinistreRepository sinistres;
    private final SinistreService service;
    private final InstructionService instruction;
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
        avancer(glace, EN_INSTRUCTION, "Dossier complet, facture du réparateur reçue.", null, 46);
        avancer(glace, ACCEPTE, "Facture conforme.", "640", 44);
        avancer(glace, INDEMNISE, "Virement effectué.", null, 41);

        Sinistre collision = sinistre(2, auto, TypeSinistre.COLLISION, jour.minusDays(6), 1, "Cours Lafayette, Lyon",
                "Choc arrière à un feu rouge, pare-chocs et hayon enfoncés. Constat amiable signé.", "2350");
        avancer(collision, EN_INSTRUCTION, "Constat reçu, devis du garage attendu.", null, 4);

        Sinistre vol = sinistre(3, tiers, TypeSinistre.VOL_VEHICULE, jour.minusDays(3), 1, "Rue Nationale, Lille",
                "Véhicule disparu dans la nuit, plainte déposée au commissariat le lendemain matin.", "7500");

        for (Sinistre s : new Sinistre[]{glace, collision, vol}) {
            service.publier("SINISTRE_" + s.getStatut(), sinistres.save(s), "");
        }
    }

    private Sinistre sinistre(int rang, ContratProjete contrat, TypeSinistre type, LocalDate survenance,
                                     int delai, String lieu, String description, String montant) {
        LocalDate declaration = survenance.plusDays(delai);
        return instruction.ouvrir("SIN-%d-%05d".formatted(declaration.getYear(), rang), contrat,
                new DemandeDeclarationDto(contrat.getId(), type, survenance, lieu, description, new BigDecimal(montant)),
                declaration,
                Instant.now().minus(ChronoUnit.DAYS.between(declaration, LocalDate.now()), ChronoUnit.DAYS));
    }

    private void avancer(Sinistre s, StatutSinistre statut, String commentaire,
                                String expertise, int ilYaJours) {
        instruction.avancer(s, statut, commentaire, expertise == null ? null : new BigDecimal(expertise), 0, SOPHIE,
                Instant.now().minus(ilYaJours, ChronoUnit.DAYS));
    }

    private ContratProjete contrat(int rang, String assureId, String nom, LocalDate effet, Set<String> garanties,
                                          int franchise) {
        return contratMapper.versEntite(new ContratEvenement(UUID.fromString("c0000000-0000-4000-8000-00000000000" + rang),
                "CTR-%d-%05d".formatted(effet.getYear(), rang), assureId, nom, "AUTO", "", "", garanties,
                BigDecimal.valueOf(franchise), "MENSUEL", BigDecimal.ONE, effet, null, null, "ACTIF", null),
                Instant.now());
    }
}
