package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.client.YousignClient;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.DemandeYousignDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.entity.DemandeSignature;
import fr.novaria.iard.contrat.enums.StatutDemandeSignature;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.exception.WebhookRefuseException;
import fr.novaria.iard.contrat.repository.DemandeSignatureRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Demande de signature et webhook : ce qui est accepté, refusé ou ignoré. */
@ExtendWith(MockitoExtension.class)
class SignatureYousignServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-03-02T09:00:00Z");
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire Martin", "claire@example.com", false);
    private static final byte[] PDF = "contenu".getBytes(StandardCharsets.UTF_8);
    /** SHA-256 de « contenu ». */
    private static final String EMPREINTE = "3016ef88e3166466281c563b984abed5412a2de823d37ed99c2af39be422fab1";
    private static final String SECRET = "secret-webhook";

    @Mock
    private DemandeSignatureRepository demandes;
    @Mock
    private ContratService contrats;
    @Mock
    private PdfContratService pdf;
    @Mock
    private YousignClient yousign;

    private final Contrat contrat = CycleVieContratServiceTest.nouveau();
    private SignatureYousignService service;

    @BeforeEach
    void preparer() {
        // Given : commun à tous les tests, un contrat à signer et Yousign activé
        contrat.setNomAssure("Claire Martin");
        service = service(true);
        lenient().when(contrats.charger(contrat.getId(), CLAIRE)).thenReturn(contrat);
        lenient().when(pdf.generer(contrat)).thenReturn(PDF);
        lenient().when(demandes.save(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    @Test
    @DisplayName("Première demande : le PDF part chez Yousign et l'assuré reçoit le lien")
    void demander() {
        // Given
        when(yousign.demanderSignature(any(), any(), any(), any(), any(), any()))
                .thenReturn(new DemandeYousignDto("dem-1", "doc-1", EMPREINTE, "http://yousign/signer/1"));

        // When
        var lien = service.demander(contrat.getId(), CLAIRE);

        // Then
        assertThat(lien.lien()).isEqualTo("http://yousign/signer/1");
        verify(yousign).demanderSignature(any(), eq(contrat.getId()), eq(lien.expireLe()), eq(PDF),
                eq(new YousignClient.Signataire("Claire", "Martin", "claire@example.com")),
                eq("http://app/contrats/" + contrat.getId() + "?signature=retour"));
    }

    @Test
    @DisplayName("Deuxième clic : la demande en cours est réutilisée, sans rappeler Yousign")
    void demandeReutilisee() {
        // Given
        when(demandes.findFirstByContratIdAndStatutAndExpireLeAfterOrderByCreeLeDesc(
                contrat.getId(), StatutDemandeSignature.EN_COURS, MAINTENANT)).thenReturn(Optional.of(demande()));

        // When / Then
        assertThat(service.demander(contrat.getId(), CLAIRE).lien()).isEqualTo("http://yousign/signer/1");
        verifyNoInteractions(yousign);
    }

    @Test
    @DisplayName("Document altéré pendant l'envoi : la demande n'est pas enregistrée")
    void documentAltere() {
        // Given : Yousign a reçu un autre document
        when(yousign.demanderSignature(any(), any(), any(), any(), any(), any()))
                .thenReturn(new DemandeYousignDto("dem-1", "doc-1", "autre-empreinte", "http://yousign/signer/1"));

        // When / Then
        var id = contrat.getId();
        assertThatThrownBy(() -> service.demander(id, CLAIRE)).isInstanceOf(ServiceIndisponibleException.class);
        verify(demandes, never()).save(any());
    }

    @Test
    @DisplayName("Yousign désactivé : aucune demande, et le webhook est refusé")
    void inactif() {
        // Given
        var inactif = service(false);
        var id = contrat.getId();
        byte[] corps = evenement("done");
        String signature = SignatureYousignService.signer(corps, SECRET);

        // When / Then
        assertThatThrownBy(() -> inactif.demander(id, CLAIRE)).isInstanceOf(ActionContratImpossibleException.class);
        assertThatThrownBy(() -> inactif.recevoir(corps, signature)).isInstanceOf(WebhookRefuseException.class);
        verifyNoInteractions(yousign, contrats);
    }

    @Test
    @DisplayName("Webhook « done » authentique : le contrat est activé à l'heure de la signature")
    void webhookSigne() {
        // Given
        DemandeSignature demande = demande();
        when(demandes.verrouiller("dem-1")).thenReturn(Optional.of(demande));

        // When
        envoyer("done");

        // Then
        assertThat(demande.getStatut()).isEqualTo(StatutDemandeSignature.SIGNEE);
        verify(contrats).activerApresSignature(contrat.getId(), EMPREINTE, Instant.parse("2026-03-02T08:59:58Z"));

        // When : Yousign renvoie le même évènement
        envoyer("done");

        // Then : toujours une seule activation
        verify(contrats).activerApresSignature(any(), any(), any());
    }

    @ParameterizedTest
    @CsvSource({"declined, REFUSEE", "expired, EXPIREE", "approved, EN_COURS"})
    @DisplayName("Refus, expiration ou autre évènement : le contrat n'est jamais activé")
    void autresEvenements(String nom, StatutDemandeSignature attendu) {
        // Given
        DemandeSignature demande = demande();
        when(demandes.verrouiller("dem-1")).thenReturn(Optional.of(demande));

        // When
        envoyer(nom);

        // Then
        assertThat(demande.getStatut()).isEqualTo(attendu);
        verifyNoInteractions(contrats);
    }

    @Test
    @DisplayName("Webhook falsifié ou sans signature : refusé avant toute lecture en base")
    void webhookFalsifie() {
        // Given : la signature d'un refus, posée sur un message « signé »
        byte[] corps = evenement("done");
        String autre = SignatureYousignService.signer(evenement("declined"), SECRET);

        // When / Then
        assertThatThrownBy(() -> service.recevoir(corps, autre)).isInstanceOf(WebhookRefuseException.class);
        assertThatThrownBy(() -> service.recevoir(corps, null)).isInstanceOf(WebhookRefuseException.class);
        verifyNoInteractions(demandes, contrats);
    }

    @Test
    @DisplayName("Webhook authentique mais illisible : refusé, pas d'erreur interne")
    void webhookIllisible() {
        // Given
        for (String texte : new String[] {"{", "{}", "null"}) {
            byte[] corps = texte.getBytes(StandardCharsets.UTF_8);
            String signature = SignatureYousignService.signer(corps, SECRET);

            // When / Then
            assertThatThrownBy(() -> service.recevoir(corps, signature)).isInstanceOf(WebhookRefuseException.class);
        }
    }

    private void envoyer(String nom) {
        byte[] corps = evenement(nom);
        service.recevoir(corps, SignatureYousignService.signer(corps, SECRET));
    }

    private static byte[] evenement(String nom) {
        return """
                {"event_id":"e1","event_name":"signature_request.%s","sandbox":true,"data":{"signature_request":
                {"id":"dem-1","status":"%s","completed_at":"2026-03-02T08:59:58.000Z","signers":[]}}}"""
                .formatted(nom, nom).getBytes(StandardCharsets.UTF_8);
    }

    private SignatureYousignService service(boolean actif) {
        var json = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return new SignatureYousignService(demandes, contrats, new CycleVieContratService(), pdf, yousign,
                new YousignProprietes(actif, null, "cle", SECRET, "http://app/contrats"), json,
                Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    private DemandeSignature demande() {
        return DemandeSignature.builder().id("dem-1").contratId(contrat.getId()).documentId("doc-1")
                .lien("http://yousign/signer/1").empreinte(EMPREINTE).statut(StatutDemandeSignature.EN_COURS)
                .expireLe(MAINTENANT.plusSeconds(60)).build();
    }

}
