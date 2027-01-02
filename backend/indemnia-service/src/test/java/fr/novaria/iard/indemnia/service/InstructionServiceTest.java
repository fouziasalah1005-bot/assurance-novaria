package fr.novaria.iard.indemnia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.indemnia.entity.Dossier;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InstructionServiceTest {

    private static final InstructionService INSTRUCTION = new InstructionService();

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
        Dossier dossier = dossier(true);

        // When / Then : les étapes interdites sont refusées, les autres passent
        refuse(dossier, StatutDossier.INDEMNISE, "", null, "TRANSITION_INTERDITE");
        avancer(dossier, StatutDossier.EN_INSTRUCTION, "", null);
        refuse(dossier, StatutDossier.REFUSE, " ", null, "MOTIF_OBLIGATOIRE");
        refuse(dossier, StatutDossier.ACCEPTE, "", null, "MONTANT_OBLIGATOIRE");
        avancer(dossier, StatutDossier.ACCEPTE, "", new BigDecimal("1200"));
        avancer(dossier, StatutDossier.INDEMNISE, "", null);

        // Then
        assertThat(dossier.getMontantIndemnise()).isEqualByComparingTo("950");
        assertThat(dossier.getEtapes()).hasSize(3);
    }

    @Test
    @DisplayName("Impossible d'accepter un sinistre non garanti")
    void nonGaranti() {
        // Given : un sinistre non couvert, en instruction
        Dossier dossier = dossier(false);
        avancer(dossier, StatutDossier.EN_INSTRUCTION, "", null);

        // When / Then
        refuse(dossier, StatutDossier.ACCEPTE, "", BigDecimal.TEN, "GARANTIE_NON_ACQUISE");
    }

    private static void refuse(Dossier d, StatutDossier cible, String texte, BigDecimal montant, String code) {
        assertThatThrownBy(() -> avancer(d, cible, texte, montant))
                .isInstanceOfSatisfying(RegleMetierException.class, e -> assertThat(e.getCode()).isEqualTo(code));
    }

    private static void avancer(Dossier d, StatutDossier cible, String commentaire, BigDecimal montant) {
        INSTRUCTION.avancer(d, cible, commentaire, montant, 0, "Nadia", Instant.now());
    }

    private static Dossier dossier(boolean garanti) {
        return Dossier.builder().statut(StatutDossier.DECLARE).garantieAcquise(garanti).analyse("Analyse")
                .franchise(new BigDecimal("250")).build();
    }
}
