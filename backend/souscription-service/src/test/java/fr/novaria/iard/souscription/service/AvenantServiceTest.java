package fr.novaria.iard.souscription.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.client.ContratClient;
import fr.novaria.iard.souscription.dto.ModificationContratDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.entity.RisqueContrat;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import fr.novaria.iard.souscription.mapper.AvenantMapper;
import fr.novaria.iard.souscription.mapper.DevisMapper;
import fr.novaria.iard.souscription.mapper.FormuleMapper;
import fr.novaria.iard.souscription.repository.DevisRepository;
import fr.novaria.iard.souscription.repository.RisqueContratRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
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

    private static final UUID CONTRAT = UUID.randomUUID();
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire Martin", "", false);
    private static final String DEVIS = """
            {"produit":"HABITATION","formule":"CONFORT","fractionnement":"MENSUEL","habitation":{
             "typeLogement":"APPARTEMENT","occupation":"LOCATAIRE","surface":45,"codePostal":"69003",
             "capitalMobilier":10000,"alarme":false,"sinistres":1,"resiliePourNonPaiement":false}}""";

    @Mock
    private RisqueContratRepository risques;
    @Mock
    private DevisRepository devis;
    @Mock
    private ContratClient contrats;

    private AvenantService service;

    @BeforeEach
    void preparer() {
        // Given : commun à tous les tests, le contrat vient du devis et n'a jamais été modifié
        service = new AvenantService(risques, devis,
                new TarificationService(new FormuleMapper(), Clock.systemDefaultZone()), new AvenantMapper(),
                new DevisMapper(new ObjectMapper().findAndRegisterModules()), contrats);
        when(devis.findByContratId(CONTRAT)).thenReturn(Optional.of(Devis.builder().id(UUID.randomUUID())
                .assureId("claire").demande(DEVIS).creeLe(LocalDate.now()).build()));
    }

    @Test
    @DisplayName("Déménagement : seule la surface change, le prix est recalculé et les déclarations sont mises à jour")
    void demenagement() {
        // Given
        ArgumentCaptor<DemandeAvenantDto> envoye = ArgumentCaptor.forClass(DemandeAvenantDto.class);
        ArgumentCaptor<RisqueContrat> garde = ArgumentCaptor.forClass(RisqueContrat.class);
        when(contrats.modifier(eq(CONTRAT), envoye.capture(), eq(CLAIRE)))
                .thenReturn(new AvenantCreeDto("CTR-1-A1", LocalDate.now().plusDays(1)));

        // When
        service.creer(CONTRAT, surface(Formule.CONFORT, 90), CLAIRE);

        // Then : (60 + 2,20 x 90) + 15 % pour le sinistre + 5 % de fractionnement, puis 9 % de taxe
        assertThat(envoye.getValue().montantEcheance()).isEqualByComparingTo("28.30");
        assertThat(envoye.getValue().objetAssure()).isEqualTo("Appartement de 90 m² (69003)");
        verify(risques).save(garde.capture());
        assertThat(garde.getValue().getAvenants()).isEqualTo(1);
        assertThat(garde.getValue().getDemande()).contains("\"surface\":90", "\"sinistres\":1");
    }

    @Test
    @DisplayName("Une demande renvoyée après une coupure garde le même identifiant d'avenant")
    void renvoi() {
        // Given
        ArgumentCaptor<DemandeAvenantDto> envoye = ArgumentCaptor.forClass(DemandeAvenantDto.class);

        // When : la première transaction a été annulée, le devis fait donc encore foi
        service.creer(CONTRAT, surface(Formule.CONFORT, 90), CLAIRE);
        service.creer(CONTRAT, surface(Formule.CONFORT, 90), CLAIRE);
        service.creer(CONTRAT, surface(Formule.CONFORT, 95), CLAIRE);

        // Then
        verify(contrats, org.mockito.Mockito.times(3)).modifier(any(), envoye.capture(), any());
        var ids = envoye.getAllValues().stream().map(DemandeAvenantDto::avenantId).toList();
        assertThat(ids.get(0)).isEqualTo(ids.get(1)).isNotEqualTo(ids.get(2));
    }

    @Test
    @DisplayName("Rien de modifié, risque refusé ou formule d'un autre produit : le contrat n'est pas touché")
    void refus() {
        // Given
        var identique = surface(Formule.CONFORT, null);
        var tropGrand = surface(Formule.CONFORT, 400);
        var autreProduit = surface(Formule.TIERS, null);

        // When / Then
        assertThatThrownBy(() -> service.creer(CONTRAT, identique, CLAIRE)).hasMessageContaining("rien modifié");
        assertThatThrownBy(() -> service.creer(CONTRAT, tropGrand, CLAIRE)).hasMessageContaining("300 m²");
        assertThatThrownBy(() -> service.creer(CONTRAT, autreProduit, CLAIRE))
                .isInstanceOf(SouscriptionRefuseeException.class);
        verifyNoInteractions(contrats);
    }

    @Test
    @DisplayName("Le contrat d'un autre assuré est introuvable")
    void contratDAutrui() {
        // Given
        Utilisateur karim = new Utilisateur("karim", "Karim Haddad", "", false);

        // When / Then
        assertThatThrownBy(() -> service.declarations(CONTRAT, karim)).isInstanceOf(RessourceIntrouvableException.class);
    }

    private static ModificationContratDto surface(Formule formule, Integer surface) {
        return new ModificationContratDto(formule, null, null, null, null, null, surface, null);
    }
}
