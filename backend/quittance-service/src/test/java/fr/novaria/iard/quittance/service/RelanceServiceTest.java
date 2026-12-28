package fr.novaria.iard.quittance.service;

import static org.assertj.core.api.Assertions.assertThat;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RelanceServiceTest {

    private static final LocalDate ECHEANCE = LocalDate.of(2026, 1, 1);

    private final RelanceService relances = new RelanceService(null, null);
    private final Quittance quittance = quittance();

    @Test
    @DisplayName("Impayé : mise en demeure après 10 jours, suspension 30 jours plus tard, résiliation 10 jours après")
    void procedureImpaye() {
        // When / Then : mise en demeure après 10 jours
        assertThat(relances.avancer(quittance, ECHEANCE.plusDays(10))).isFalse();
        etape(ECHEANCE.plusDays(11), StatutQuittance.MISE_EN_DEMEURE);

        // When / Then : suspension 30 jours plus tard
        assertThat(relances.avancer(quittance, ECHEANCE.plusDays(41))).isFalse();
        etape(ECHEANCE.plusDays(42), StatutQuittance.GARANTIES_SUSPENDUES);

        // When / Then : résiliation 10 jours après
        assertThat(relances.avancer(quittance, ECHEANCE.plusDays(52))).isFalse();
        etape(ECHEANCE.plusDays(53), StatutQuittance.RESILIATION);
    }

    @Test
    @DisplayName("Un retard très ancien ne saute aucune étape de la procédure")
    void uneEtapeALaFois() {
        // When / Then
        etape(ECHEANCE.plusYears(1), StatutQuittance.MISE_EN_DEMEURE);
        assertThat(relances.avancer(quittance, ECHEANCE.plusYears(1))).isFalse();
    }

    @Test
    @DisplayName("Une quittance payée n'est plus relancée")
    void quittancePayee() {
        // Given
        quittance.setStatut(StatutQuittance.PAYEE);

        // When / Then
        assertThat(relances.avancer(quittance, ECHEANCE.plusYears(1))).isFalse();
    }

    private void etape(LocalDate jour, StatutQuittance attendu) {
        assertThat(relances.avancer(quittance, jour)).isTrue();
        assertThat(quittance.getStatut()).isEqualTo(attendu);
    }

    static Quittance quittance() {
        ContratAFacturer contrat = ContratAFacturer.builder().id(UUID.randomUUID()).numero("CTR-2026-00001")
                .assureId("claire").nomAssure("Claire").montantEcheance(new BigDecimal("42.00")).build();
        return new QuittanceMapper().versEntite(contrat, ECHEANCE, ECHEANCE.plusMonths(1).minusDays(1));
    }
}
