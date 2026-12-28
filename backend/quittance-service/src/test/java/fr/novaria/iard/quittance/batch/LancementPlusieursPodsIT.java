package fr.novaria.iard.quittance.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import fr.novaria.iard.quittance.dto.EtatTraitementDto;
import fr.novaria.iard.quittance.enums.EtatTraitement;
import fr.novaria.iard.quittance.enums.IncidentSimule;
import fr.novaria.iard.quittance.exception.TraitementImpossibleException;
import fr.novaria.iard.quittance.service.ContratAFacturerService;
import fr.novaria.iard.quittance.service.SuiviTraitementService;
import fr.novaria.iard.quittance.service.TraitementService;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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

/** Appels simultanés, comme s'ils arrivaient sur plusieurs pods : toute l'exclusion se joue dans la base partagée. */
@Testcontainers
@SpringBootTest(properties = {"iard.demo=true",
        "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false", "spring.kafka.admin.auto-create=false"})
class LancementPlusieursPodsIT {

    private static final int APPELS = 5;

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
    private JdbcTemplate jdbc;

    @BeforeEach
    void portefeuille() {
        // Given : commun à tous les tests, 2 000 contrats et aucun batch lancé
        jdbc.execute("truncate appel_cotisation, quittance, contrat_a_facturer, verrou_traitement");
        jdbc.execute("truncate batch_job_instance cascade");
        contrats.ajouterContratsFictifs(2000);
    }

    @Test
    @DisplayName("5 lancements manuels simultanés : un seul démarre, les autres sont refusés")
    void lancementsManuels() throws Exception {
        // When
        List<Long> lances = simultanement(() -> traitements.genererQuittances(YearMonth.now(), IncidentSimule.AUCUN).execution());

        // Then
        assertThat(lances).hasSize(1);
        assertThat(compter("batch_job_execution")).isEqualTo(1);
        attendre(lances.getFirst());
    }

    @Test
    @DisplayName("Appel planifié répété : même exécution, puis état terminé sans rien refaire")
    void appelsPlanifies() throws Exception {
        // When
        List<Long> suivies = simultanement(() -> traitements.planifierGeneration(null).execution());

        // Then
        assertThat(suivies).isNotEmpty();
        assertThat(suivies.stream().distinct()).hasSize(1);
        EtatTraitementDto fin = attendre(suivies.getFirst());
        long quittances = compter("quittance");

        // When / Then : un appel après la fin ne refait rien
        assertThat(traitements.planifierGeneration(null)).isEqualTo(fin);
        assertThat(compter("batch_job_execution")).isEqualTo(1);
        assertThat(compter("quittance")).isEqualTo(quittances).isPositive();
    }

    @Test
    @DisplayName("Pod arrêté en plein traitement : une seule reprise, et le CronJob suit la nouvelle exécution")
    void podArrete() throws Exception {
        // Given : un batch dont le pod a été tué
        long id = traitements.planifierGeneration(null).execution();
        attendre(id);
        abandonner(id);
        assertThat(traitements.planifierGeneration(null)).isEqualTo(new EtatTraitementDto(id, EtatTraitement.EN_COURS));

        // When : tous les pods tentent la reprise
        simultanement(() -> {
            traitements.reprendreInterrompues();
            return 0L;
        });

        // Then
        assertThat(attendre(id).execution()).isGreaterThan(id);
        assertThat(compter("batch_job_execution")).isEqualTo(2);
    }

    @Test
    @DisplayName("Après un échec, un nouvel appel planifié reprend la même instance")
    void nouvelAppelApresEchec() {
        // Given : un batch en échec
        long id = traitements.planifierGeneration(null).execution();
        attendre(id);
        jdbc.update("update batch_job_execution set status = 'FAILED', exit_code = 'FAILED'");
        assertThat(suivi.etat(id).etat()).isEqualTo(EtatTraitement.EN_ECHEC);

        // When / Then
        assertThat(attendre(traitements.planifierGeneration(null).execution()).execution()).isGreaterThan(id);
        assertThat(compter("batch_job_instance")).isEqualTo(1);
    }

    @Test
    @DisplayName("Verrou d'un pod disparu : refusé tant qu'il est valable, repris une fois expiré")
    void verrouExpire() {
        // Given : un verrou encore valable
        jdbc.update("insert into verrou_traitement values ('generationQuittances', gen_random_uuid(), now() + interval '1 hour')");

        // When / Then
        assertThatThrownBy(() -> traitements.planifierGeneration(null)).isInstanceOf(TraitementImpossibleException.class);

        // Given : le verrou a expiré
        jdbc.update("update verrou_traitement set expire_le = now() - interval '1 second'");

        // When
        attendre(traitements.planifierGeneration(null).execution());

        // Then
        assertThat(compter("verrou_traitement")).isZero();
    }

    /** Lance les appels au même instant et renvoie les numéros obtenus ; un refus « déjà en cours » est attendu. */
    private static List<Long> simultanement(Callable<Long> appel) throws Exception {
        CyclicBarrier depart = new CyclicBarrier(APPELS);
        List<Long> obtenus = new ArrayList<>();
        try (ExecutorService pods = Executors.newFixedThreadPool(APPELS)) {
            List<Future<Long>> reponses = new ArrayList<>();
            for (int i = 0; i < APPELS; i++) {
                reponses.add(pods.submit(() -> {
                    depart.await();
                    return appel.call();
                }));
            }
            for (Future<Long> reponse : reponses) {
                try {
                    obtenus.add(reponse.get());
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(TraitementImpossibleException.class);
                }
            }
        }
        return obtenus;
    }

    /** État laissé en base par un pod tué : l'exécution semble en cours, mais plus aucun lot n'est validé. */
    private void abandonner(long id) {
        LocalDateTime ilYaDixMinutes = LocalDateTime.now().minusMinutes(10);
        for (String table : List.of("batch_job_execution", "batch_step_execution")) {
            jdbc.update("update " + table + " set status = 'STARTED', exit_code = 'UNKNOWN', end_time = null, "
                    + "last_updated = ?, create_time = ? where job_execution_id = ?", ilYaDixMinutes, ilYaDixMinutes, id);
        }
    }

    private EtatTraitementDto attendre(long id) {
        await().atMost(Duration.ofSeconds(60)).until(() -> suivi.etat(id).etat() == EtatTraitement.TERMINE);
        return suivi.etat(id);
    }

    private long compter(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
