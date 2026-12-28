package fr.novaria.iard.quittance.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.quittance.dto.ExecutionDto;
import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.enums.IncidentSimule;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import fr.novaria.iard.quittance.service.ContratAFacturerService;
import fr.novaria.iard.quittance.service.SuiviTraitementService;
import fr.novaria.iard.quittance.service.TraitementService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {"iard.demo=true",
        "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false", "spring.kafka.admin.auto-create=false"})
class GenerationQuittancesIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private TraitementService traitements;
    @Autowired
    private SuiviTraitementService suivi;
    @Autowired
    private ContratAFacturerService contrats;
    @Autowired
    private QuittanceRepository quittances;
    @Autowired
    private QuittanceMapper mapper;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void portefeuille() {
        // Given : commun à tous les tests, 5 000 contrats et aucune quittance
        jdbc.execute("truncate appel_cotisation, quittance, contrat_a_facturer");
        contrats.ajouterContratsFictifs(5000);
    }

    @Test
    @DisplayName("Retry : une erreur passagère est rejouée sans perte ni doublon")
    void erreurPassagere() {
        // When
        ExecutionDto e = executer(IncidentSimule.ERREUR_PASSAGERE, "COMPLETED");

        // Then
        assertThat(e.nouveauxEssais()).isEqualTo(1);
        assertThat(e.anomalies()).isEqualTo(5);
        assertThat(e.lus()).isEqualTo(5000);
        assertThat(e.creees()).isEqualTo(compter("quittance")).isEqualTo(compter("appel_cotisation"));

        // When / Then : une relance ne crée rien
        assertThat(executer().creees()).isZero();
    }

    @Test
    @DisplayName("Reprise manuelle : repart du 5e lot, et une seule fois")
    void repriseApresPanne() {
        // Given : un batch arrêté au 5e lot
        ExecutionDto echec = executer(IncidentSimule.PANNE, "FAILED");
        long avant = compter("quittance");

        assertThat(avant).isPositive().isEqualTo(echec.creees());
        assertThat(echec.reprenable()).isTrue();
        assertThat(echec.cause()).isEqualTo("Panne simulée au 5e lot");

        // When
        ExecutionDto reprise = attendre(traitements.reprendre(echec.id()).execution(), "COMPLETED");

        // Then
        assertThat(reprise.lus()).isEqualTo(3000); // les 4 premiers lots de 500 ne sont pas relus
        assertThat(reprise.reprise()).isTrue();
        assertThat(avant + reprise.creees()).isEqualTo(compter("quittance"));
        assertThat(reprise.montant()).isPositive();
        assertThat(executer().creees()).isZero(); // aucun contrat oublié
        assertThatThrownBy(() -> traitements.reprendre(echec.id())).isInstanceOf(RegleMetierException.class);
    }

    @Test
    @DisplayName("Arrêt brutal : l'exécution abandonnée est clôturée puis reprise automatiquement")
    void repriseApresArretBrutal() {
        // Given : un batch dont le service a été tué
        long id = executer(IncidentSimule.PANNE, "FAILED").id();
        // État laissé en base par un service tué en plein traitement
        LocalDateTime ilYaDixMinutes = LocalDateTime.now().minusMinutes(10);
        for (String table : List.of("batch_job_execution", "batch_step_execution")) {
            jdbc.update("update " + table + " set status = 'STARTED', exit_code = 'UNKNOWN', exit_message = '', "
                    + "end_time = null, last_updated = ?, create_time = ? where job_execution_id = ?",
                    ilYaDixMinutes, ilYaDixMinutes, id);
        }

        // When / Then : un nouveau lancement est refusé
        assertThatThrownBy(() -> traitements.genererQuittances(YearMonth.now(), IncidentSimule.AUCUN))
                .isInstanceOf(RegleMetierException.class);

        // When
        traitements.reprendreInterrompues();

        // Then
        assertThat(derniere(id).statut()).isEqualTo("FAILED");
        long suivante = suivi.dernieresExecutions().getFirst().id();
        assertThat(suivante).isGreaterThan(id);
        assertThat(attendre(suivante, "COMPLETED").lus()).isEqualTo(3000);
        assertThat(executer().creees()).isZero();
    }

    @Test
    @DisplayName("5 000 contrats : anomalies ignorées, et aucun doublon si le traitement est relancé")
    void volumeEtIdempotence() {
        // When
        ExecutionDto premiere = executer();
        long quittances = compter("quittance");

        // Then
        assertThat(premiere.lus()).isEqualTo(5000);
        assertThat(premiere.anomalies()).isEqualTo(5);
        assertThat(premiere.creees()).isEqualTo(quittances).isPositive();
        assertThat(premiere.lus()).isEqualTo(premiere.ecrits() + premiere.sansEcheance() + premiere.anomalies());
        assertThat(compter("appel_cotisation")).isEqualTo(quittances);

        BigDecimal total = jdbc.queryForObject("select sum(montant) from quittance", BigDecimal.class);
        assertThat(premiere.montant()).isEqualByComparingTo(total).isPositive();

        // When
        ExecutionDto seconde = executer();

        // Then
        assertThat(seconde.creees()).isZero();
        assertThat(seconde.montant()).isEqualByComparingTo(total);
        assertThat(compter("quittance")).isEqualTo(quittances);
    }

    @Test
    @DisplayName("Relances : la quittance en retard avance d'une étape, celle du jour n'est pas lue")
    void relances() {
        // Given
        LocalDate jour = LocalDate.now();
        UUID enRetard = enregistrer(jour.minusDays(11));
        UUID recente = enregistrer(jour);

        // When
        ExecutionDto relance = attendre(traitements.relancerImpayes(jour).execution(), "COMPLETED");

        // Then
        assertThat(relance.lus()).isEqualTo(1);
        assertThat(relance.ecrits()).isEqualTo(1);
        assertThat(quittances.findById(enRetard).orElseThrow().getStatut()).isEqualTo(StatutQuittance.MISE_EN_DEMEURE);
        assertThat(quittances.findById(recente).orElseThrow().getStatut()).isEqualTo(StatutQuittance.EMISE);
    }

    private UUID enregistrer(LocalDate echeance) {
        ContratAFacturer contrat = ContratAFacturer.builder().id(UUID.randomUUID()).numero("CTR-" + echeance)
                .assureId("claire").nomAssure("Claire").montantEcheance(BigDecimal.TEN).build();
        return quittances.save(mapper.versEntite(contrat, echeance, echeance.plusMonths(1))).getId();
    }

    private ExecutionDto executer() {
        return executer(IncidentSimule.AUCUN, "COMPLETED");
    }

    private ExecutionDto executer(IncidentSimule incident, String statut) {
        return attendre(traitements.genererQuittances(YearMonth.now(), incident).execution(), statut);
    }

    private ExecutionDto attendre(long id, String statut) {
        await().atMost(Duration.ofSeconds(60)).until(() -> derniere(id).fin() != null);
        assertThat(derniere(id).statut()).isEqualTo(statut);
        return derniere(id);
    }

    private ExecutionDto derniere(long id) {
        return suivi.dernieresExecutions().stream().filter(e -> e.id() == id).findFirst().orElseThrow();
    }

    private long compter(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
