package fr.novaria.iard.contrat.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Couche JPA seule, sur un vrai PostgreSQL créé par les scripts Flyway : ni controller, ni service, ni Kafka.
 * Chaque test s'exécute dans une transaction annulée à la fin (rollback) : la base reste vide pour le suivant.
 * Nommé *IT, car il a besoin de Docker.
 */
@DataJpaTest
@Testcontainers
class ContratRepositoryIT {

    private static final LocalDate JOUR = LocalDate.of(2026, 6, 15);

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private ContratRepository contrats;

    @Test
    @DisplayName("Recherche : les filtres se combinent et un critère absent est ignoré")
    void rechercher() {
        // Given
        enregistrer("CTR-1", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio bleue", null);
        enregistrer("CTR-2", "claire", Produit.HABITATION, StatutContrat.ACTIF, "Appartement", null);
        enregistrer("CTR-3", "karim", Produit.AUTO, StatutContrat.RESILIE, "Clio rouge", null);

        // When / Then
        assertThat(numeros(null, null, null, "")).containsExactly("CTR-1", "CTR-2", "CTR-3");
        assertThat(numeros("claire", null, null, "")).containsExactly("CTR-1", "CTR-2");
        assertThat(numeros(null, null, Produit.AUTO, "clio")).containsExactly("CTR-1", "CTR-3");
        assertThat(numeros("claire", StatutContrat.RESILIE, null, "")).isEmpty();
    }

    @Test
    @DisplayName("Pagination : une page de deux contrats, et le nombre total")
    void pagination() {
        // Given
        for (int i = 1; i <= 3; i++) {
            enregistrer("CTR-" + i, "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", null);
        }

        // When
        Page<Contrat> page = contrats.rechercher(null, null, null, "", PageRequest.of(0, 2));

        // Then
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("À clôturer : contrats actifs ou suspendus dont la date de fin est atteinte")
    void aCloturer() {
        // Given
        enregistrer("FINI", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", JOUR);
        enregistrer("SUSPENDU", "claire", Produit.AUTO, StatutContrat.SUSPENDU, "Clio", JOUR.minusDays(1));
        enregistrer("DEMAIN", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", JOUR.plusDays(1));
        enregistrer("SANS-FIN", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", null);
        enregistrer("DEJA-CLOS", "claire", Produit.AUTO, StatutContrat.RESILIE, "Clio", JOUR.minusDays(1));

        // When / Then
        assertThat(contrats.aCloturer(JOUR)).extracting(Contrat::getNumero)
                .containsExactlyInAnyOrder("FINI", "SUSPENDU");
    }

    @Test
    @DisplayName("Indicateurs : nombre de contrats et somme des primes par produit et statut")
    void repartition() {
        // Given
        enregistrer("CTR-1", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", null);
        enregistrer("CTR-2", "karim", Produit.AUTO, StatutContrat.ACTIF, "Golf", null);

        // When / Then
        assertThat(contrats.repartition()).singleElement().satisfies(r -> {
            assertThat(r.getProduit()).isEqualTo(Produit.AUTO);
            assertThat(r.getNombre()).isEqualTo(2);
            assertThat(r.getPrimes()).isEqualByComparingTo("960.00");
        });
    }

    @Test
    @DisplayName("La base refuse un second contrat pour le même devis")
    void devisUnique() {
        // Given
        Contrat premier = enregistrer("CTR-1", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", null);
        Contrat doublon = contrat("CTR-2", "claire", Produit.AUTO, StatutContrat.ACTIF, "Clio", null);
        doublon.setDevisId(premier.getDevisId());

        // When / Then
        assertThat(contrats.findByDevisId(premier.getDevisId())).contains(premier);
        assertThatThrownBy(() -> contrats.saveAndFlush(doublon)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private List<String> numeros(String assureId, StatutContrat statut, Produit produit, String texte) {
        return contrats.rechercher(assureId, statut, produit, texte, PageRequest.of(0, 10, Sort.by("numero")))
                .map(Contrat::getNumero).getContent();
    }

    private Contrat enregistrer(String numero, String assureId, Produit produit, StatutContrat statut, String objet,
                                LocalDate dateFin) {
        return contrats.saveAndFlush(contrat(numero, assureId, produit, statut, objet, dateFin));
    }

    private static Contrat contrat(String numero, String assureId, Produit produit, StatutContrat statut, String objet,
                                   LocalDate dateFin) {
        return Contrat.builder().id(UUID.randomUUID()).numero(numero).devisId(UUID.randomUUID()).assureId(assureId)
                .nomAssure("Nom de " + assureId).produit(produit).formule("TIERS").libelleFormule("Au tiers")
                .garanties("RESPONSABILITE_CIVILE").fractionnement(Fractionnement.ANNUEL).objetAssure(objet)
                .primeTtc(new BigDecimal("480.00")).montantEcheance(new BigDecimal("480.00"))
                .franchise(new BigDecimal("300")).ibanFin("0189").dateEffet(JOUR.minusMonths(6)).dateFin(dateFin)
                .statut(statut).creeLe(Instant.parse("2026-01-01T09:00:00Z")).build();
    }
}
