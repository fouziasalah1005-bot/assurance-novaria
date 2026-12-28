package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CycleVieContratServiceTest {

    private static final LocalDate SIGNATURE = LocalDate.of(2026, 3, 2);

    private final CycleVieContratService cycleVie = new CycleVieContratService();

    @Test
    @DisplayName("Renonciation possible jusqu'au 14e jour inclus")
    void renonciation() {
        // Given
        Contrat contrat = signe();

        // When / Then : accepté le 14e jour, refusé le 15e
        assertThat(cycleVie.renonciationPossible(contrat, SIGNATURE.plusDays(14))).isTrue();
        assertThat(cycleVie.renonciationPossible(contrat, SIGNATURE.plusDays(15))).isFalse();

        // When
        cycleVie.renoncer(contrat, SIGNATURE.plusDays(14));

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(contrat.getMotifFin()).isEqualTo(MotifFin.RENONCIATION);
    }

    @Test
    @DisplayName("Résiliation à la demande : refusée avant un an, puis effective un mois plus tard")
    void resiliationInfraAnnuelle() {
        // Given
        Contrat contrat = signe();
        LocalDate veille = SIGNATURE.plusYears(1).minusDays(1);

        // When / Then : refusé la veille du premier anniversaire
        assertThatThrownBy(() -> cycleVie.resilierSurDemande(contrat, veille))
                .isInstanceOf(ActionContratImpossibleException.class);

        // When : la demande arrive après un an
        LocalDate demande = SIGNATURE.plusYears(1);
        cycleVie.resilierSurDemande(contrat, demande);

        // Then
        assertThat(contrat.getStatut()).as("couvert pendant le préavis").isEqualTo(StatutContrat.ACTIF);
        assertThat(cycleVie.cloturerSiEchu(contrat, demande.plusMonths(1))).isTrue();
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.RESILIE);
    }

    @Test
    @DisplayName("Un contrat suspendu pour impayé est réactivé après régularisation")
    void suspension() {
        // Given
        Contrat contrat = signe();

        // When
        cycleVie.suspendre(contrat, SIGNATURE.plusMonths(2));

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.SUSPENDU);

        // When
        cycleVie.reactiver(contrat);

        // Then
        assertThat(contrat.getStatut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(contrat.getSuspenduDepuis()).isNull();
    }

    @Test
    @DisplayName("Une signature tardive décale la date d'effet : pas de garantie rétroactive")
    void signatureTardive() {
        // Given : la date d'effet demandée est le 2 mars
        Contrat contrat = nouveau();

        // When : la signature a lieu le 10 mars
        cycleVie.activer(contrat, Instant.parse("2026-03-10T09:00:00Z"), "empreinte");

        // Then
        assertThat(contrat.getDateEffet()).isEqualTo(LocalDate.of(2026, 3, 10));
    }

    private Contrat signe() {
        Contrat contrat = nouveau();
        cycleVie.activer(contrat, Instant.parse("2026-03-02T09:00:00Z"), "empreinte");
        return contrat;
    }

    static Contrat nouveau() {
        return Contrat.builder().id(UUID.randomUUID()).numero("CTR-TEST").assureId("assure-1").nomAssure("Claire Martin")
                .formule("CONFORT").objetAssure("Appartement").primeTtc(new BigDecimal("210.00"))
                .dateEffet(SIGNATURE).statut(StatutContrat.EN_ATTENTE_SIGNATURE).build();
    }
}
