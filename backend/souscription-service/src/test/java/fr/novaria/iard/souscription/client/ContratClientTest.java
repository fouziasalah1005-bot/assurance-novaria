package fr.novaria.iard.souscription.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ContratClientTest {

    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Hélène Martin", "", false);
    private static final DemandeContratDto DEMANDE = new DemandeContratDto(UUID.randomUUID(), "AUTO", "TIERS", "Au tiers",
            null, null, "MENSUEL", null, null, null, "0189", null);

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer serveur = MockRestServiceServer.bindTo(http).build();
    private final ContratClient client = new ContratClient(http, "http://contrat", "secret");

    @Test
    @DisplayName("L'identité de l'assuré et le secret accompagnent l'appel")
    void identite() {
        // Given : contrat-service attend ces en-têtes
        UUID id = UUID.randomUUID();
        serveur.expect(requestTo("http://contrat/api/v1/contrats"))
                .andExpect(header("X-Gateway-Secret", "secret")).andExpect(header("X-User-Id", "claire"))
                .andExpect(header("X-User-Role", "assure,service")).andExpect(header("X-User-Name", "H%C3%A9l%C3%A8ne+Martin"))
                .andRespond(withSuccess("{\"id\":\"" + id + "\",\"numero\":\"CTR-1\"}", MediaType.APPLICATION_JSON));

        // When / Then
        assertThat(client.creer(DEMANDE, CLAIRE).id()).isEqualTo(id);
    }

    @Test
    @DisplayName("Une erreur de contrat-service devient « service indisponible »")
    void panne() {
        // Given
        serveur.expect(requestTo("http://contrat/api/v1/contrats")).andRespond(withServerError());

        // When / Then
        assertThatThrownBy(() -> client.creer(DEMANDE, CLAIRE)).isInstanceOf(ServiceIndisponibleException.class);
    }

    @Test
    @DisplayName("Avenant refusé par contrat-service : l'assuré reçoit le motif, pas « service indisponible »")
    void avenantRefuse() {
        // Given
        UUID id = UUID.randomUUID();
        serveur.expect(requestTo("http://contrat/api/v1/contrats/" + id + "/avenants"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"status\":422,\"detail\":\"Contrat suspendu\"}"));
        DemandeAvenantDto demande = new DemandeAvenantDto(UUID.randomUUID(), "TIERS", "Au tiers", null, null, null, null, null);

        // When / Then
        assertThatThrownBy(() -> client.modifier(id, demande, CLAIRE)).isInstanceOf(SouscriptionRefuseeException.class)
                .hasMessage("Contrat suspendu");
    }
}
