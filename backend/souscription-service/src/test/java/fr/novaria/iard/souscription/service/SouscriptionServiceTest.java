package fr.novaria.iard.souscription.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.client.ContratClient;
import fr.novaria.iard.souscription.dto.DemandeSouscriptionDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.mapper.SouscriptionMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SouscriptionServiceTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 3, 2);
    private static final String IBAN = "FR76 3000 6000 0112 3456 7890 189";
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire Martin", "", false);

    @Mock
    private DevisService devis;
    @Mock
    private ContratClient contrats;
    @Captor
    private ArgumentCaptor<DemandeContratDto> envoyee;
    private SouscriptionService service;

    @BeforeEach
    void preparer() {
        service = new SouscriptionService(devis, new SouscriptionMapper(), contrats,
                Clock.fixed(JOUR.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Une demande valable crée le contrat et y rattache le devis, sans transmettre l'IBAN complet")
    void souscriptionValidee() {
        // Given
        Devis source = Devis.builder().id(UUID.randomUUID()).reference("DEV-1").assureId("claire")
                .produit(Produit.HABITATION).formule(Formule.CONFORT).fractionnement(Fractionnement.MENSUEL).build();
        ContratCreeDto cree = new ContratCreeDto(UUID.randomUUID(), "CTR-1");
        when(devis.utiliser(source.getId(), CLAIRE)).thenReturn(source);
        when(contrats.creer(envoyee.capture(), eq(CLAIRE))).thenReturn(cree);

        // When
        var reponse = service.souscrire(demande(source.getId(), JOUR.plusDays(60), IBAN), CLAIRE);

        // Then
        assertThat(reponse.numeroContrat()).isEqualTo("CTR-1");
        assertThat(source.getContratId()).isEqualTo(cree.id());
        assertThat(envoyee.getValue().ibanFin()).isEqualTo("0189");
        assertThat(envoyee.getValue().garanties()).contains("VOL", "DEGAT_DES_EAUX");
    }

    @Test
    @DisplayName("Date d'effet passée ou au-delà de 60 jours : le devis n'est pas consommé")
    void dateEffet() {
        // When / Then
        assertThatThrownBy(() -> service.souscrire(demande(UUID.randomUUID(), JOUR.minusDays(1), IBAN), CLAIRE))
                .hasMessageContaining("60 jours");
        assertThatThrownBy(() -> service.souscrire(demande(UUID.randomUUID(), JOUR.plusDays(61), IBAN), CLAIRE))
                .hasMessageContaining("60 jours");

        // Then
        verifyNoInteractions(devis, contrats);
    }

    @Test
    @DisplayName("IBAN incorrect : le devis n'est pas consommé")
    void iban() {
        // When / Then
        assertThatThrownBy(() -> service.souscrire(demande(UUID.randomUUID(), JOUR, "FR76 0000"), CLAIRE))
                .hasMessageContaining("IBAN");

        // Then
        verifyNoInteractions(devis, contrats);
    }

    private static DemandeSouscriptionDto demande(UUID devisId, LocalDate dateEffet, String iban) {
        return new DemandeSouscriptionDto(devisId, dateEffet, iban, true);
    }
}
