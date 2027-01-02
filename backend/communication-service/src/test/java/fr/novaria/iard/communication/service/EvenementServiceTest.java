package fr.novaria.iard.communication.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.entity.Notification;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Qui est prévenu, et avec quel message, pour chaque évènement métier. */
@ExtendWith(MockitoExtension.class)
class EvenementServiceTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final LocalDate JOUR = LocalDate.of(2026, 3, 2);

    @Mock
    private JournalService journal;
    @Mock
    private DossierService dossiers;
    @Mock
    private NotificationService notifications;
    @Captor
    private ArgumentCaptor<String> destinataire;
    @Captor
    private ArgumentCaptor<String> titre;
    @Captor
    private ArgumentCaptor<String> texte;
    @Captor
    private ArgumentCaptor<String> lien;

    private final ObjectMapper json = JsonMapper.builder().findAndAddModules().build();
    private EvenementService service;

    @BeforeEach
    void preparer() {
        service = new EvenementService(new LecteurEvenements(json), journal, dossiers, notifications);
    }

    @Test
    @DisplayName("Contrat souscrit : l'assuré et les gestionnaires sont prévenus, le chatbot connaît le contrat")
    void contratSouscrit() {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterContrat(contrat("CONTRAT_SOUSCRIT", "ACTIF"));

        // Then
        verifierNotifications(2);
        assertThat(destinataire.getAllValues()).containsExactly("claire", Notification.GESTIONNAIRES);
        assertThat(texte.getAllValues().getFirst()).contains("prend effet le 02/03/2026");
        assertThat(lien.getAllValues()).containsOnly("/contrats/" + ID);
        assertThat(dossierEnregistre()).extracting(Dossier::getReference, Dossier::getNature, Dossier::getStatut)
                .containsExactly("CTR-2026-00001", "CONTRAT", "ACTIF");
    }

    @Test
    @DisplayName("Contrat résilié : la date de fin est annoncée à l'assuré et aux gestionnaires")
    void contratResilie() {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterContrat(contrat("CONTRAT_RESILIE", "RESILIE"));

        // Then
        verifierNotifications(2);
        assertThat(destinataire.getAllValues()).containsExactly("claire", Notification.GESTIONNAIRES);
        assertThat(texte.getAllValues()).allMatch(t -> t.contains("prend fin le 02/04/2026"));
    }

    @Test
    @DisplayName("Avenant : l'assuré et les gestionnaires connaissent le montant des prochaines échéances")
    void contratModifie() {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterContrat(contrat("CONTRAT_MODIFIE", "ACTIF"));

        // Then
        verifierNotifications(2);
        assertThat(destinataire.getAllValues()).containsExactly("claire", Notification.GESTIONNAIRES);
        assertThat(texte.getAllValues()).allMatch(t -> t.contains("prochaines échéances") && t.matches(".*\\d,\\d{2} €\\."));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "CONTRAT_SUSPENDU  | Garanties suspendues | ne vous couvre plus   | /quittances",
            "CONTRAT_REACTIVE  | Garanties rétablies  | vous couvre de nouveau| /contrats/00000000-0000-4000-8000-000000000001"})
    @DisplayName("Suspension et rétablissement : seul l'assuré est prévenu")
    void garanties(String type, String titreAttendu, String extrait, String lienAttendu) {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterContrat(contrat(type, "SUSPENDU"));

        // Then
        verify(notifications).notifier(any(), eq("claire"), eq(titreAttendu), contains(extrait), eq(lienAttendu));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "true  | Claire Martin : Vol.",
            "false | Claire Martin : Vol. Garantie a priori non acquise."})
    @DisplayName("Sinistre déclaré : le gestionnaire est averti si la garantie semble non acquise")
    void sinistreDeclare(boolean garantieAcquise, String texteGestionnaire) {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterSinistre(sinistre("SINISTRE_DECLARE", garantieAcquise, null));

        // Then
        verify(notifications).notifier(any(), eq("claire"), eq("Déclaration SIN-2026-00001 reçue"), contains("(vol)"),
                eq("/sinistres/" + ID));
        verify(notifications).notifier(any(), eq(Notification.GESTIONNAIRES), eq("Nouveau sinistre SIN-2026-00001"),
                eq(texteGestionnaire), eq("/sinistres/" + ID));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "SINISTRE_EN_INSTRUCTION | Sinistre SIN-2026-00001 en cours d'étude | pris en charge votre dossier. Voir photos",
            "SINISTRE_EXPERTISE      | Expertise demandée                       | Un expert va évaluer",
            "SINISTRE_ACCEPTE        | Sinistre SIN-2026-00001 accepté          | 750,50 €",
            "SINISTRE_REFUSE         | Sinistre SIN-2026-00001 refusé           | Motif : Voir photos",
            "SINISTRE_INDEMNISE      | Indemnité versée                         | 750,50 € pour le dossier"})
    @DisplayName("Chaque étape du sinistre est annoncée à l'assuré, avec le commentaire du gestionnaire")
    void etapesDuSinistre(String type, String titreAttendu, String extrait) {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterSinistre(sinistre(type, true, "Voir photos"));

        // Then
        verify(notifications).notifier(any(), eq("claire"), eq(titreAttendu), contains(extrait), eq("/sinistres/" + ID));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "QUITTANCE_EMISE      | claire        | Appel de cotisation    | à régler à partir du 02/03/2026 | /quittances",
            "QUITTANCE_PAYEE      | claire        | Paiement reçu          | 20,47 € pour le contrat CTR-1   | /quittances",
            "MISE_EN_DEMEURE      | claire        | Mise en demeure        | sous 30 jours                   | /quittances",
            "GARANTIES_SUSPENDUES | gestionnaires | Suspension pour impayé | Claire Martin : 20,47 €         | /contrats/00000000-0000-4000-8000-000000000001"})
    @DisplayName("Quittances et impayés : le bon destinataire reçoit le bon message")
    void quittances(String type, String qui, String titreAttendu, String extrait, String lienAttendu) {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterQuittance(quittance(type));

        // Then
        verify(notifications).notifier(any(), eq(qui), eq(titreAttendu), contains(extrait), eq(lienAttendu));
    }

    @Test
    @DisplayName("Le code de signature est transmis à l'assuré, mais jamais écrit dans le journal")
    void codeMasque() {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterDemande(message(Topics.NOTIFICATIONS, "CODE_SIGNATURE",
                new DemandeNotification("claire", "Code de signature : 482913", "Saisissez ce code.", "/contrats/1")));

        // Then
        ArgumentCaptor<String> contenu = ArgumentCaptor.forClass(String.class);
        verify(journal).journaliser(any(), contenu.capture());
        assertThat(contenu.getValue()).contains("masqué").doesNotContain("482913");
        verify(notifications).notifier(any(), eq("claire"), contains("482913"), any(), eq("/contrats/1"));
    }

    @Test
    @DisplayName("Un message livré deux fois par Kafka ne notifie personne la seconde fois")
    void doublon() {
        // Given : ces messages ont déjà été reçus
        when(journal.journaliser(any(), any())).thenReturn(false);

        // When
        service.traiterContrat(contrat("CONTRAT_SOUSCRIT", "ACTIF"));
        service.traiterSinistre(sinistre("SINISTRE_DECLARE", true, null));
        service.traiterQuittance(quittance("QUITTANCE_EMISE"));
        service.traiterDemande(message(Topics.NOTIFICATIONS, "CODE_SIGNATURE",
                new DemandeNotification("claire", "Code", "Texte", "/")));

        // Then
        verifyNoInteractions(notifications, dossiers);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CONTRAT_CLOTURE", "TYPE_AJOUTE_PLUS_TARD"})
    @DisplayName("Un type sans notification prévue met le dossier à jour, sans erreur")
    void typeSansNotification(String type) {
        // Given : un message jamais reçu
        nouveauMessage();

        // When
        service.traiterContrat(contrat(type, "RESILIE"));
        service.traiterSinistre(sinistre(type, true, null));
        service.traiterQuittance(quittance(type));

        // Then
        ArgumentCaptor<Dossier> dossier = ArgumentCaptor.forClass(Dossier.class);
        verify(dossiers, atLeast(3)).actualiser(dossier.capture());
        assertThat(dossier.getAllValues()).extracting(Dossier::getReference, Dossier::getNature).containsExactly(
                tuple("CTR-2026-00001", "CONTRAT"), tuple("SIN-2026-00001", "SINISTRE"), tuple("QUI-1", "QUITTANCE"));
        verifyNoInteractions(notifications);
    }

    private void nouveauMessage() {
        when(journal.journaliser(any(), any())).thenReturn(true);
    }

    private void verifierNotifications(int nombre) {
        verify(notifications, org.mockito.Mockito.times(nombre)).notifier(any(), destinataire.capture(), titre.capture(),
                texte.capture(), lien.capture());
    }

    private Dossier dossierEnregistre() {
        ArgumentCaptor<Dossier> dossier = ArgumentCaptor.forClass(Dossier.class);
        verify(dossiers).actualiser(dossier.capture());
        return dossier.getValue();
    }

    private MessageRecuDto contrat(String type, String statut) {
        return message(Topics.CONTRATS, type, new ContratEvenement(ID, "CTR-2026-00001", "claire", "Claire Martin",
                "HABITATION", "CONFORT", "Appartement", Set.of("VOL"), new BigDecimal("200"), "MENSUEL",
                new BigDecimal("20.47"), JOUR, JOUR.plusMonths(1), null, statut, null));
    }

    private MessageRecuDto sinistre(String type, boolean garantieAcquise, String commentaire) {
        return message(Topics.SINISTRES, type, new SinistreEvenement(ID, "SIN-2026-00001", "CTR-2026-00001", "claire",
                "Claire Martin", "Vol", "DECLARE", garantieAcquise, new BigDecimal("750.50"), commentaire, null));
    }

    private MessageRecuDto quittance(String type) {
        return message(Topics.QUITTANCES, type, new QuittanceEvenement(ID, "QUI-1", ID, "CTR-1", "claire",
                "Claire Martin", new BigDecimal("20.47"), JOUR, "EMISE", JOUR));
    }

    private MessageRecuDto message(String topic, String type, Object donnees) {
        return new MessageRecuDto(topic, 0, 1, new Evenement(UUID.randomUUID(), type, "cle",
                Instant.parse("2026-03-02T09:00:00Z"), "corr-1", json.valueToTree(donnees)));
    }
}
