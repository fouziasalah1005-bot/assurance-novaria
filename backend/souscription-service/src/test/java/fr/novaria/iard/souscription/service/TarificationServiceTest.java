package fr.novaria.iard.souscription.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.LigneTarifDto;
import fr.novaria.iard.souscription.dto.RisqueAutoDto;
import fr.novaria.iard.souscription.dto.RisqueHabitationDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Occupation;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.enums.TypeLogement;
import fr.novaria.iard.souscription.mapper.FormuleMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class TarificationServiceTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 6, 15);
    private final TarificationService service = new TarificationService(new FormuleMapper(),
            Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneId.of("Europe/Paris")));

    @Test
    @DisplayName("Conducteur expérimenté au bonus 0,50 : la prime de base est divisée par deux")
    void bonusMaximal() {
        // When
        TarifDto tarif = service.calculer(auto(Formule.TIERS, 6, JOUR.minusYears(10), "0.50", 0, false));

        // Then
        // 320 € x 0,50 = 160 € HT, + 18 % de taxes
        assertThat(tarif.primeHt()).isEqualByComparingTo("160.00");
        assertThat(tarif.primeTtc()).isEqualByComparingTo("188.80");
    }

    @ParameterizedTest(name = "permis de {0} mois : coefficient {1}")
    @CsvSource({"3, 2.00", "11, 2.00", "12, 1.50", "24, 1.25", "36, 1.00", "120, 1.00"})
    @DisplayName("Surprime novice : 100 % la première année puis dégressive")
    void surprimeNovice(int mois, BigDecimal attendu) {
        // When / Then
        assertThat(TarificationService.surprimeNovice(JOUR.minusMonths(mois), JOUR)).isEqualByComparingTo(attendu);
    }

    @ParameterizedTest(name = "CRM {0}, {1} sinistre(s), non-paiement {2} : {3}")
    @CsvSource({
            "1.51, 0, false, MALUS_TROP_ELEVE",
            "1.00, 3, false, SINISTRALITE_TROP_ELEVEE",
            "1.00, 0, true, RESILIE_NON_PAIEMENT"})
    @DisplayName("Risques auto refusés")
    void refus(String crm, int sinistres, boolean nonPaiement, String code) {
        // Given
        DemandeTarifDto demande = auto(Formule.TIERS, 6, JOUR.minusYears(10), crm, sinistres, nonPaiement);

        // When / Then
        assertThatThrownBy(() -> service.calculer(demande))
                .isInstanceOfSatisfying(RegleMetierException.class, e -> assertThat(e.getCode()).isEqualTo(code));
    }

    @Test
    @DisplayName("Un malus de 1,50 exactement reste accepté")
    void malusLimite() {
        // When / Then
        assertThat(service.calculer(auto(Formule.TIERS, 6, JOUR.minusYears(10), "1.50", 2, false)).primeHt())
                .isEqualByComparingTo("480.00");
    }

    @ParameterizedTest
    @EnumSource(Fractionnement.class)
    @DisplayName("La somme des échéances est égale à la prime annuelle, quel que soit le fractionnement")
    void echeances(Fractionnement fractionnement) {
        // Given
        DemandeTarifDto base = auto(Formule.TOUS_RISQUES, 9, JOUR.minusYears(2), "0.85", 0, false);

        // When
        TarifDto tarif = service.calculer(new DemandeTarifDto(base.produit(), base.formule(), fractionnement, base.auto(), null));

        // Then
        assertThat(tarif.montantEcheance().multiply(BigDecimal.valueOf(tarif.echeancesParAn())))
                .isEqualByComparingTo(tarif.primeTtc());
        assertThat(tarif.primeHt().add(tarif.taxes())).isEqualByComparingTo(tarif.primeTtc());
    }

    @Test
    @DisplayName("Le détail du prix explique l'intégralité de la prime hors taxes")
    void detailCoherent() {
        // When
        TarifDto tarif = service.calculer(auto(Formule.TOUS_RISQUES, 9, JOUR.minusYears(2), "0.85", 0, false));

        // Then
        assertThat(tarif.detail().stream().map(LigneTarifDto::impact).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(tarif.primeHt());
    }

    @Test
    @DisplayName("Habitation : une alarme réduit la prime, plus de 300 m² impose une étude")
    void habitation() {
        // When / Then : même logement, avec puis sans alarme
        assertThat(service.calculer(habitation(70, true)).primeTtc())
                .isLessThan(service.calculer(habitation(70, false)).primeTtc());

        // Given
        DemandeTarifDto tropGrand = habitation(301, false);

        // When / Then
        assertThatThrownBy(() -> service.calculer(tropGrand)).hasMessageContaining("300 m²");
    }

    private static DemandeTarifDto auto(Formule formule, int chevaux, LocalDate permis, String crm, int sinistres,
                                     boolean nonPaiement) {
        return new DemandeTarifDto(Produit.AUTO, formule, Fractionnement.ANNUEL, new RisqueAutoDto("Clio", chevaux,
                new BigDecimal("18000"), "35000", LocalDate.of(1990, 1, 1), permis, new BigDecimal(crm), sinistres,
                nonPaiement), null);
    }

    private static DemandeTarifDto habitation(int surface, boolean alarme) {
        return new DemandeTarifDto(Produit.HABITATION, Formule.CONFORT, Fractionnement.ANNUEL, null,
                new RisqueHabitationDto(TypeLogement.APPARTEMENT, Occupation.LOCATAIRE, surface, "35000",
                        new BigDecimal("15000"), alarme, 0, false));
    }
}
