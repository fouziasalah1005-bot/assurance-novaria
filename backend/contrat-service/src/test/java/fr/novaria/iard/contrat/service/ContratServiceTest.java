package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.ContratDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.mapper.ContratMapper;
import fr.novaria.iard.contrat.repository.ContratRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Impayés, fin de contrat et droits d'accès : ce qui change dans le contrat et ce qui est publié. */
@ExtendWith(MockitoExtension.class)
class ContratServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 6, 15);
    private static final YousignProprietes SANS_YOUSIGN = new YousignProprietes(false, null, "", "", "");
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire Martin", "", false);
    private static final Utilisateur KARIM = new Utilisateur("karim", "Karim Haddad", "", false);
    private static final Utilisateur SOPHIE = new Utilisateur("sophie", "Sophie Renard", "", true);

    @Mock
    private ContratRepository contrats;
    @Mock
    private SignatureService signature;
    @Mock
    private PublicateurEvenements publicateur;

    private Contrat contrat;
    private ContratService service;

    @BeforeEach
    void preparer() {
        // Given : commun à tous les tests, un contrat actif depuis 3 mois
        service = new ContratService(contrats, signature, SANS_YOUSIGN, new CycleVieContratService(), new ContratMapper(), publicateur,
                Clock.fixed(AUJOURDHUI.atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        contrat = actifDepuis(AUJOURDHUI.minusMonths(3));
        lenient().when(contrats.findById(contrat.getId())).thenReturn(Optional.of(contrat));
    }

    @Test
    @DisplayName("Impayé : suspension, puis rétablissement après paiement, chacun publié une seule fois")
    void suspensionPuisRegularisation() {
        // When : l'impayé est signalé deux fois
        appliquer("GARANTIES_SUSPENDUES");
        appliquer("GARANTIES_SUSPENDUES");

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.SUSPENDU);
        assertThat(contrat.getSuspenduDepuis()).isEqualTo(AUJOURDHUI);
        assertThat(publie("CONTRAT_SUSPENDU").suspenduDepuis()).isEqualTo(AUJOURDHUI);

        // When : l'impayé est réglé
        appliquer("IMPAYES_REGULARISES");

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(publie("CONTRAT_REACTIVE").statut()).isEqualTo("ACTIF");
        verifyNoMoreInteractions(publicateur);
    }

    @Test
    @DisplayName("Un contrat suspendu et toujours impayé est résilié pour non-paiement")
    void resiliationPourImpaye() {
        // Given
        contrat.setStatut(StatutContrat.SUSPENDU);

        // When
        appliquer("RESILIATION_IMPAYE");

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(publie("CONTRAT_RESILIE").motif()).isEqualTo("NON_PAIEMENT");
    }

    @ParameterizedTest
    @ValueSource(strings = {"RESILIATION_IMPAYE", "IMPAYES_REGULARISES", "QUITTANCE_EMISE", "QUITTANCE_PAYEE"})
    @DisplayName("Un contrat actif n'est ni résilié pour impayé ni republié sans raison")
    void contratActifInchange(String type) {
        // When
        appliquer(type);

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.ACTIF);
        verifyNoInteractions(publicateur);
    }

    @Test
    @DisplayName("Une quittance d'un contrat inconnu est ignorée sans erreur")
    void contratInconnu() {
        // When
        service.appliquerQuittance("GARANTIES_SUSPENDUES", quittance(UUID.randomUUID()));

        // Then
        verifyNoInteractions(publicateur);
    }

    @Test
    @DisplayName("Assuré : résiliation refusée avant un an, et rien n'est publié")
    void resiliationTropTot() {
        // When / Then : le contrat n'a que 3 mois
        UUID id = contrat.getId();
        assertThatThrownBy(() -> service.resilier(id, CLAIRE)).isInstanceOf(ActionContratImpossibleException.class);

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.ACTIF);
        verifyNoInteractions(publicateur);
    }

    @Test
    @DisplayName("Assuré : après un an, le contrat couvre encore pendant un mois de préavis")
    void resiliationParLAssure() {
        // Given : un contrat d'un an
        contrat.setDateEffet(AUJOURDHUI.minusYears(1));

        // When
        ContratDto resultat = service.resilier(contrat.getId(), CLAIRE);

        // Then
        assertThat(resultat.statut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(resultat.dateFin()).isEqualTo(AUJOURDHUI.plusMonths(1));
        assertThat(publie("CONTRAT_RESILIE").motif()).isEqualTo("RESILIATION_INFRA_ANNUELLE");
    }

    @Test
    @DisplayName("Gestionnaire : résiliation immédiate, sans attendre un an")
    void resiliationParLAssureur() {
        // When
        ContratDto resultat = service.resilier(contrat.getId(), SOPHIE);

        // Then
        assertThat(resultat.statut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(resultat.motifFin()).isEqualTo(MotifFin.DECISION_ASSUREUR);
        assertThat(resultat.dateFin()).isEqualTo(AUJOURDHUI);
    }

    @Test
    @DisplayName("Renonciation dans les 14 jours : le contrat prend fin le jour même")
    void renonciation() {
        // Given : un contrat signé il y a 5 jours
        contrat.setSigneLe(Instant.parse("2026-06-10T09:00:00Z"));

        // When / Then
        assertThat(service.renoncer(contrat.getId(), CLAIRE).statut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(publie("CONTRAT_RESILIE").motif()).isEqualTo("RENONCIATION");
    }

    @Test
    @DisplayName("Le contrat d'un autre assuré est introuvable, quelle que soit l'action")
    void contratDAutrui() {
        // When / Then : Karim essaie chaque action sur le contrat de Claire
        UUID id = contrat.getId();
        assertThatThrownBy(() -> service.consulter(id, KARIM)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.resilier(id, KARIM)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.renoncer(id, KARIM)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.signer(id, "123456", KARIM)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.renvoyerCode(id, KARIM)).isInstanceOf(RessourceIntrouvableException.class);

        // Then
        verifyNoInteractions(publicateur, signature);
    }

    @Test
    @DisplayName("Clôture quotidienne : seul un contrat arrivé à sa date de fin est clos et publié")
    void cloture() {
        // Given : un contrat fini aujourd'hui, un autre qui finit demain
        Contrat encoreCouvert = actifDepuis(AUJOURDHUI.minusYears(2));
        encoreCouvert.setDateFin(AUJOURDHUI.plusDays(1));
        contrat.setDateFin(AUJOURDHUI);
        when(contrats.aCloturer(AUJOURDHUI)).thenReturn(List.of(contrat, encoreCouvert));

        // When
        service.cloturerContratsEchus();

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(encoreCouvert.getStatut()).isEqualTo(StatutContrat.ACTIF);
        verify(publicateur).publier(eq(Topics.CONTRATS), eq("CONTRAT_CLOTURE"), eq(contrat.getId().toString()), any());
        verify(publicateur, never()).publier(any(), any(), eq(encoreCouvert.getId().toString()), any());
    }

    private void appliquer(String type) {
        service.appliquerQuittance(type, quittance(contrat.getId()));
    }

    /** Vérifie aussi que l'évènement n'est publié qu'une fois. */
    private ContratEvenement publie(String type) {
        ArgumentCaptor<ContratEvenement> evenement = ArgumentCaptor.forClass(ContratEvenement.class);
        verify(publicateur).publier(eq(Topics.CONTRATS), eq(type), eq(contrat.getId().toString()), evenement.capture());
        return evenement.getValue();
    }

    private static QuittanceEvenement quittance(UUID contratId) {
        return new QuittanceEvenement(UUID.randomUUID(), "QUI-1", contratId, "CTR-1", "claire", "Claire Martin",
                new BigDecimal("20.47"), AUJOURDHUI.minusMonths(2), "EMISE", AUJOURDHUI);
    }

    private static Contrat actifDepuis(LocalDate date) {
        return Contrat.builder().id(UUID.randomUUID()).numero("CTR-1").assureId("claire").nomAssure("Claire Martin")
                .produit(Produit.HABITATION).formule("CONFORT").libelleFormule("Confort").garanties("VOL,INCENDIE")
                .fractionnement(Fractionnement.MENSUEL).objetAssure("Appartement").primeTtc(new BigDecimal("245.64"))
                .dateEffet(date).signeLe(date.atTime(9, 0).toInstant(ZoneOffset.UTC)).statut(StatutContrat.ACTIF).build();
    }
}
