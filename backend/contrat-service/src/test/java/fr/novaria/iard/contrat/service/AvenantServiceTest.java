package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.entity.Avenant;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.mapper.AvenantMapper;
import fr.novaria.iard.contrat.repository.AvenantRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvenantServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 6, 15);
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire Martin", "", false);
    private static final DemandeAvenantDto DEMANDE = new DemandeAvenantDto(UUID.randomUUID(), "INTEGRAL", "Intégral",
            Set.of("VOL", "ASSISTANCE"), new BigDecimal("100"), "Maison de 90 m² (69003)", new BigDecimal("480.00"),
            new BigDecimal("40.00"));

    @Mock
    private AvenantRepository avenants;
    @Mock
    private ContratService contrats;

    private Contrat contrat;
    private AvenantService service;

    @BeforeEach
    void preparer() {
        // Given : commun à tous les tests, un contrat Confort actif
        service = new AvenantService(avenants, contrats, new CycleVieContratService(), new AvenantMapper(),
                Clock.fixed(AUJOURDHUI.atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        contrat = Contrat.builder().id(UUID.randomUUID()).numero("CTR-1").statut(StatutContrat.ACTIF)
                .formule("CONFORT").libelleFormule("Confort").garanties("VOL").objetAssure("Appartement de 45 m² (69003)")
                .franchise(new BigDecimal("200")).primeTtc(new BigDecimal("245.64"))
                .montantEcheance(new BigDecimal("20.47")).dateEffet(AUJOURDHUI.minusMonths(3)).build();
        when(contrats.charger(contrat.getId(), CLAIRE)).thenReturn(contrat);
        lenient().when(avenants.save(any())).then(returnsFirstArg());
    }

    @Test
    @DisplayName("L'avenant garde l'avant et l'après, modifie le contrat et publie CONTRAT_MODIFIE")
    void avenant() {
        // Given : le contrat a déjà eu un avenant
        when(avenants.countByContratId(contrat.getId())).thenReturn(1);

        // When
        AvenantCreeDto cree = service.creer(contrat.getId(), DEMANDE, CLAIRE);

        // Then
        assertThat(cree).isEqualTo(new AvenantCreeDto("CTR-1-A2", AUJOURDHUI.plusDays(1)));
        ArgumentCaptor<Avenant> enregistre = ArgumentCaptor.forClass(Avenant.class);
        verify(avenants).save(enregistre.capture());
        assertThat(enregistre.getValue().getAncienneFormule()).isEqualTo("Confort");
        assertThat(enregistre.getValue().getAnciennePrime()).isEqualByComparingTo("245.64");
        assertThat(contrat.getFormule()).isEqualTo("INTEGRAL");
        assertThat(contrat.getMontantEcheance()).isEqualByComparingTo("40");
        assertThat(contrat.getGaranties()).contains("ASSISTANCE");
        verify(contrats).publier("CONTRAT_MODIFIE", contrat);
    }

    @Test
    @DisplayName("Le même avenant reçu deux fois n'est appliqué qu'une fois")
    void doublon() {
        // Given : l'avenant existe déjà
        when(avenants.findById(DEMANDE.avenantId())).thenReturn(Optional.of(
                Avenant.builder().id(DEMANDE.avenantId()).rang(1).dateEffet(AUJOURDHUI.plusDays(1)).build()));

        // When
        AvenantCreeDto cree = service.creer(contrat.getId(), DEMANDE, CLAIRE);

        // Then
        assertThat(cree.numero()).isEqualTo("CTR-1-A1");
        assertThat(contrat.getFormule()).isEqualTo("CONFORT");
        verify(avenants, never()).save(any());
        verify(contrats, never()).publier(any(), any());
    }

    @Test
    @DisplayName("Contrat suspendu ou en cours de résiliation : avenant refusé, rien n'est publié")
    void refus() {
        // Given
        UUID id = contrat.getId();
        contrat.setStatut(StatutContrat.SUSPENDU);

        // When / Then
        assertThatThrownBy(() -> service.creer(id, DEMANDE, CLAIRE)).isInstanceOf(ActionContratImpossibleException.class);

        // Given
        contrat.setStatut(StatutContrat.ACTIF);
        contrat.setDateFin(AUJOURDHUI.plusMonths(1));

        // When / Then
        assertThatThrownBy(() -> service.creer(id, DEMANDE, CLAIRE)).isInstanceOf(ActionContratImpossibleException.class);
        verify(contrats, never()).publier(any(), any());
    }

    @Test
    @DisplayName("Contrat qui n'a pas commencé : l'avenant prend effet avec le contrat")
    void contratFutur() {
        // Given
        contrat.setDateEffet(AUJOURDHUI.plusDays(20));

        // When / Then
        assertThat(service.creer(contrat.getId(), DEMANDE, CLAIRE).dateEffet()).isEqualTo(AUJOURDHUI.plusDays(20));
    }
}
