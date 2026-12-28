package fr.novaria.iard.sinistre.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.entity.ContratProjete;
import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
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

class InstructionServiceTest {

    private static final InstructionService INSTRUCTION =
            new InstructionService(new AnalyseCouvertureService(), new SinistreMapper());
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

    @ParameterizedTest(name = "{0} € - {1} % - franchise {2} € = {3} €")
    @CsvSource({"1000, 0, 250, 750.00", "1000, 20, 250, 550.00", "200, 0, 250, 0.00", "333.33, 10, 0, 300.00"})
    @DisplayName("Indemnité = dommages - vétusté - franchise, jamais négative")
    void indemnite(BigDecimal dommages, int vetuste, BigDecimal franchise, BigDecimal attendu) {
        // When / Then
        assertThat(InstructionService.indemnite(dommages, vetuste, franchise)).isEqualTo(attendu);
    }

    @Test
    @DisplayName("L'instruction suit la machine à états")
    void transitions() {
        // Given
        Sinistre sinistre = declarer(contrat(null, null), TypeSinistre.COLLISION, SURVENANCE);

        // When / Then : les étapes interdites sont refusées, les autres passent
        refuse(sinistre, StatutSinistre.INDEMNISE, "", null, "TRANSITION_INTERDITE");
        avancer(sinistre, StatutSinistre.EN_INSTRUCTION, "", null);
        refuse(sinistre, StatutSinistre.REFUSE, " ", null, "MOTIF_OBLIGATOIRE");
        refuse(sinistre, StatutSinistre.ACCEPTE, "", null, "MONTANT_OBLIGATOIRE");
        avancer(sinistre, StatutSinistre.ACCEPTE, "", new BigDecimal("1200"));
        avancer(sinistre, StatutSinistre.INDEMNISE, "", null);

        // Then
        assertThat(sinistre.getMontantIndemnise()).isEqualByComparingTo("950");
        assertThat(sinistre.getEtapes()).hasSize(4);
    }

    @Test
    @DisplayName("Impossible d'accepter un sinistre non garanti")
    void nonGaranti() {
        // Given : un sinistre non couvert, en instruction
        Sinistre sinistre = declarer(contrat(null, null), TypeSinistre.INCENDIE_VEHICULE, SURVENANCE);
        avancer(sinistre, StatutSinistre.EN_INSTRUCTION, "", null);

        // When / Then
        refuse(sinistre, StatutSinistre.ACCEPTE, "", BigDecimal.TEN, "GARANTIE_NON_ACQUISE");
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

    private static void refuse(Sinistre s, StatutSinistre cible, String texte, BigDecimal montant, String code) {
        assertThatThrownBy(() -> avancer(s, cible, texte, montant))
                .isInstanceOfSatisfying(RegleMetierException.class, e -> assertThat(e.getCode()).isEqualTo(code));
    }

    private static void avancer(Sinistre s, StatutSinistre cible, String commentaire, BigDecimal montant) {
        INSTRUCTION.avancer(s, cible, commentaire, montant, 0, "Sophie", Instant.now());
    }

    private static Sinistre declarer(ContratProjete contrat, TypeSinistre type, LocalDate jour) {
        return INSTRUCTION.ouvrir("SIN-TEST", contrat, new DemandeDeclarationDto(contrat.getId(), type, SURVENANCE, "Lyon",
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
