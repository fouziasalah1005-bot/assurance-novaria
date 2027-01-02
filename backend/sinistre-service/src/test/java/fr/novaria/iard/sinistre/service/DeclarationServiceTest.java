package fr.novaria.iard.sinistre.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.mapper.ContratProjeteMapper;
import fr.novaria.iard.sinistre.mapper.SinistreMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeclarationServiceTest {

    private static final DeclarationService DECLARATIONS =
            new DeclarationService(new AnalyseCouvertureService(), new SinistreMapper());
    private static final ContratProjeteMapper CONTRATS = new ContratProjeteMapper();

    private static final LocalDate EFFET = LocalDate.of(2026, 1, 1);
    /** Un vendredi. */
    private static final LocalDate SURVENANCE = LocalDate.of(2026, 5, 15);

    @ParameterizedTest(name = "{0} déclaré le {1} : hors délai = {2}")
    @CsvSource({
            "VOL_VEHICULE, 2026-05-19, false", "VOL_VEHICULE, 2026-05-20, true",
            "COLLISION, 2026-05-22, false", "COLLISION, 2026-05-23, true"})
    @DisplayName("Délai : 2 jours ouvrés pour un vol, 5 pour les autres sinistres, hors week-end")
    void delais(TypeSinistre type, LocalDate declaration, boolean horsDelai) {
        // When / Then
        assertThat(declarer(contrat(null, null), type, declaration).isHorsDelai()).isEqualTo(horsDelai);
    }

    @Test
    @DisplayName("Garantie absente, contrat suspendu ou terminé : non couvert")
    void couverture() {
        // When / Then
        assertThat(declarer(contrat(null, null), TypeSinistre.COLLISION, SURVENANCE).isGarantieAcquise()).isTrue();
        assertThat(declarer(contrat(null, null), TypeSinistre.INCENDIE_VEHICULE, SURVENANCE).getAnalyse())
                .contains("formule");
        assertThat(declarer(contrat(null, SURVENANCE), TypeSinistre.COLLISION, SURVENANCE).getAnalyse())
                .contains("suspendues");
        assertThat(declarer(contrat(SURVENANCE, null), TypeSinistre.COLLISION, SURVENANCE).getAnalyse())
                .contains("fin du contrat");
        assertThat(declarer(contrat(null, SURVENANCE.plusDays(1)), TypeSinistre.COLLISION, SURVENANCE)
                .isGarantieAcquise()).as("sinistre survenu avant la suspension").isTrue();
    }

    @ParameterizedTest(name = "suspendu du {0} au paiement le {1} : garanti = {2}")
    @CsvSource({"2026-05-10, 2026-05-20, false", "2026-05-10, 2026-05-15, false", "2026-05-15, 2026-05-15, false",
            "2026-05-10, 2026-05-14, true", "2026-05-16, 2026-05-20, true"})
    @DisplayName("Payer ne garantit pas après coup un sinistre survenu le 15 mai pendant la suspension")
    void suspensionTerminee(LocalDate debut, LocalDate paiement, boolean garanti) {
        // Given : un contrat suspendu, puis payé
        ContratProjete contrat = contrat(null, debut);
        new ContratProjeteService(null, CONTRATS).appliquer(contrat, evenement(contrat.getId(), null, null),
                paiement.atTime(12, 0).toInstant(ZoneOffset.UTC));

        // When
        Sinistre sinistre = declarer(contrat, TypeSinistre.COLLISION, LocalDate.of(2026, 5, 22));

        // Then
        assertThat(contrat.getSuspenduDepuis()).isNull();
        assertThat(sinistre.isGarantieAcquise()).isEqualTo(garanti);
        assertThat(sinistre.getAnalyse().contains("suspendues")).isEqualTo(!garanti);
    }

    @Test
    @DisplayName("Date future ou type d'un autre produit : déclaration rejetée")
    void rejets() {
        // Given
        ContratProjete contrat = contrat(null, null);
        LocalDate veille = SURVENANCE.minusDays(1);

        // When / Then
        assertThatThrownBy(() -> declarer(contrat, TypeSinistre.COLLISION, veille)).hasMessageContaining("futur");
        assertThatThrownBy(() -> declarer(contrat, TypeSinistre.CAMBRIOLAGE, SURVENANCE))
                .hasMessageContaining("ne correspond pas");
    }

    private static Sinistre declarer(ContratProjete contrat, TypeSinistre type, LocalDate jour) {
        return DECLARATIONS.ouvrir("SIN-TEST", contrat, new DemandeDeclarationDto(contrat.getId(), type, SURVENANCE, "Lyon",
                "Description", BigDecimal.TEN), jour, Instant.now());
    }

    private static ContratProjete contrat(LocalDate fin, LocalDate suspension) {
        return CONTRATS.versEntite(evenement(UUID.randomUUID(), fin, suspension), Instant.EPOCH);
    }

    private static ContratEvenement evenement(UUID id, LocalDate fin, LocalDate suspension) {
        return new ContratEvenement(id, "CTR-TEST", "a", "Claire", "AUTO", "", "",
                Set.of("DOMMAGES_TOUS_ACCIDENTS", "VOL"), new BigDecimal("250"), "ANNUEL", BigDecimal.TEN, EFFET, fin,
                suspension, "ACTIF", null);
    }
}
