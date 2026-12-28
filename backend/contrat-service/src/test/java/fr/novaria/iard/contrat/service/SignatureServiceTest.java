package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.contrat.entity.CodeSignature;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.repository.CodeSignatureRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SignatureServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-03-02T09:00:00Z");

    @Mock
    private CodeSignatureRepository codes;
    @Mock
    private PublicateurEvenements publicateur;
    @Captor
    private ArgumentCaptor<CodeSignature> codeEnregistre;
    @Captor
    private ArgumentCaptor<DemandeNotification> notification;

    private final Contrat contrat = CycleVieContratServiceTest.nouveau();
    private SignatureService service;
    private String codeRecu;

    @BeforeEach
    void envoyerUnCode() {
        // Given : commun à tous les tests, un code vient d'être envoyé
        service = new SignatureService(codes, new CycleVieContratService(), publicateur, Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        service.envoyerCode(contrat);
        verify(codes).save(codeEnregistre.capture());
        verify(publicateur).publier(eq(Topics.NOTIFICATIONS), any(), any(), notification.capture());
        codeRecu = notification.getValue().titre().replaceAll("\\D", "");
        when(codes.verrouiller(contrat.getId())).thenReturn(Optional.of(codeEnregistre.getValue()));
    }

    @Test
    @DisplayName("Le bon code active le contrat, scelle l'empreinte et détruit le code")
    void bonCode() {
        // Given : le code n'est pas enregistré en clair
        assertThat(codeEnregistre.getValue().getEmpreinte()).as("jamais stocké en clair").doesNotContain(codeRecu);

        // When
        service.signer(contrat, codeRecu);

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(contrat.getEmpreinteSignature()).hasSize(64);
        verify(codes).delete(codeEnregistre.getValue());
    }

    @Test
    @DisplayName("Après 3 erreurs, même le bon code est refusé")
    void troisEssais() {
        // Given : trois essais avec un mauvais code
        String mauvais = codeRecu.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> service.signer(contrat, mauvais)).hasMessageContaining("incorrect");
        }

        // When / Then : le bon code arrive trop tard
        assertThatThrownBy(() -> service.signer(contrat, codeRecu)).hasMessageContaining("plus valable");
    }

    @Test
    @DisplayName("Le code expire après 10 minutes")
    void expiration() {
        // Given : 10 minutes ont passé
        var plusTard = new SignatureService(codes, new CycleVieContratService(), publicateur,
                Clock.fixed(MAINTENANT.plus(Duration.ofMinutes(10)), ZoneOffset.UTC));

        // When / Then
        assertThatThrownBy(() -> plusTard.signer(contrat, codeRecu)).hasMessageContaining("plus valable");
    }
}
