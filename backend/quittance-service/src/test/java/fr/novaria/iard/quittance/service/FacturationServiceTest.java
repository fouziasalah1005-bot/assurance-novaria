package fr.novaria.iard.quittance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.exception.AnomalieFacturationException;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FacturationServiceTest {

    private static final YearMonth JANVIER = YearMonth.of(2026, 1);
    private static final String IBAN = "FR7630006000011234567890189";
    private static final String IBAN_INCORRECT = "FR7630006000011234567890188";

    private final FacturationService facturation = new FacturationService(null, new QuittanceMapper());

    @Test
    @DisplayName("IBAN valide, ou déjà contrôlé à la souscription : la quittance est calculée")
    void ibanAccepte() {
        // When / Then
        assertThat(facturation.calculer(contrat("42.00", IBAN), JANVIER)).isPresent();
        assertThat(facturation.calculer(contrat("42.00", null), JANVIER)).isPresent();
    }

    @Test
    @DisplayName("IBAN incorrect : le contrat est écarté, sans écrire l'IBAN dans le message")
    void ibanIncorrect() {
        // Given
        ContratAFacturer contrat = contrat("42.00", IBAN_INCORRECT);

        // When / Then
        assertThatThrownBy(() -> facturation.calculer(contrat, JANVIER))
                .isInstanceOf(AnomalieFacturationException.class)
                .hasMessage("IBAN incorrect sur le contrat CTR-2026-00001");
    }

    @Test
    @DisplayName("Montant nul : le contrat est écarté")
    void montantIncorrect() {
        // Given
        ContratAFacturer contrat = contrat("0.00", IBAN);

        // When / Then
        assertThatThrownBy(() -> facturation.calculer(contrat, JANVIER))
                .isInstanceOf(AnomalieFacturationException.class)
                .hasMessageContaining("Montant d'échéance incorrect");
    }

    private static ContratAFacturer contrat(String montant, String iban) {
        return ContratAFacturer.builder().id(UUID.randomUUID()).numero("CTR-2026-00001").assureId("claire")
                .nomAssure("Claire").fractionnement("MENSUEL").montantEcheance(new BigDecimal(montant)).iban(iban)
                .dateEffet(LocalDate.of(2026, 1, 1)).build();
    }
}
