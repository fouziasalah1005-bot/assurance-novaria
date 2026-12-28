package fr.novaria.iard.communication.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.repository.DossierRepository;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChatbotServiceTest {

    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire", "", false);
    private final DossierRepository dossiers = mock(DossierRepository.class);
    private ChatbotService chatbot;

    @BeforeEach
    void preparer() throws IOException {
        chatbot = new ChatbotService(new AnalyseurIntention(new ObjectMapper()), dossiers);
        when(dossiers.findByAssureIdAndNatureOrderByMajLeDesc(any(), any())).thenReturn(List.of());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Où en est mon sinistre ?                            | MES_SINISTRES",
            "ou en est mon dossier svp                           | MES_SINISTRES",
            "Bonjour, j'ai eu un accident hier soir              | DECLARER",
            "on m'a volé ma voiture cette nuit                   | DECLARER",
            "Combien de jours ai-je pour déclarer ?              | DELAI",
            "C'est quoi la franchise ?                           | FRANCHISE",
            "je voudrais résilier mon assurance                  | RESILIER",
            "Quelle est la différence entre tiers et tous risques| FORMULES",
            "Combien dois-je payer ?                             | MES_PAIEMENTS",
            "Comment marche le bonus-malus ?                     | BONUS_MALUS",
            "Bonjour                                             | SALUTATION",
            "Quelle est la recette de la tarte aux pommes ?      | INCONNUE",
            "azerty                                              | INCONNUE"})
    @DisplayName("Reconnaissance de l'intention")
    void intentions(String question, String attendue) {
        // When / Then
        assertThat(chatbot.repondre(question, CLAIRE).intention()).isEqualTo(attendue);
    }

    @Test
    @DisplayName("Un assuré ne peut pas interroger le dossier d'un autre")
    void confidentialite() {
        // Given : le dossier de Karim
        Dossier dossier = new Dossier("SIN-2026-00001", "SINISTRE", "karim", "Vol", "EN_INSTRUCTION", Instant.now());
        when(dossiers.findById("SIN-2026-00001")).thenReturn(Optional.of(dossier));

        // When / Then : Claire ne le voit pas, Karim le voit
        assertThat(chatbot.repondre("statut de sin-2026-00001 ?", CLAIRE).intention()).isEqualTo("DOSSIER_INTROUVABLE");
        assertThat(chatbot.repondre("statut de sin-2026-00001 ?", new Utilisateur("karim", "Karim", "", false)).texte())
                .contains("en cours d'étude");
    }

    @Test
    @DisplayName("Paiements : les quittances payées ou annulées ne sont pas à régler")
    void resteAPayer() {
        // Given
        when(dossiers.findByAssureIdAndNatureOrderByMajLeDesc("claire", "QUITTANCE")).thenReturn(List.of(
                quittance("QUI-1", "EMISE"), quittance("QUI-2", "PAYEE"), quittance("QUI-3", "ANNULEE")));

        // When / Then
        assertThat(chatbot.repondre("Combien dois-je payer ?", CLAIRE).texte())
                .contains("QUI-1", "à payer").doesNotContain("QUI-2", "QUI-3");
    }

    @Test
    @DisplayName("Le statut d'une quittance annulée est écrit en français correct")
    void quittanceAnnulee() {
        // Given
        when(dossiers.findById("QUI-2026-00001")).thenReturn(Optional.of(quittance("QUI-2026-00001", "ANNULEE")));

        // When / Then
        assertThat(chatbot.repondre("QUI-2026-00001", CLAIRE).texte()).endsWith(": annulée.");
    }

    @Test
    @DisplayName("Un gestionnaire doit donner une référence : il n'a pas de contrats à son nom")
    void gestionnaire() {
        // When / Then
        assertThat(chatbot.repondre("Quels sont mes contrats ?", new Utilisateur("sophie", "Sophie", "", true)).texte())
                .contains("donnez-moi une référence");
    }

    private static Dossier quittance(String reference, String statut) {
        return new Dossier(reference, "QUITTANCE", "claire", "20,47 €", statut, Instant.now());
    }
}
