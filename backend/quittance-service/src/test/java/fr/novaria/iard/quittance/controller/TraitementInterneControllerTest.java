package fr.novaria.iard.quittance.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.commun.securite.SecuriteConfiguration;
import fr.novaria.iard.quittance.dto.EtatTraitementDto;
import fr.novaria.iard.quittance.enums.EtatTraitement;
import fr.novaria.iard.quittance.exception.TraitementImpossibleException;
import fr.novaria.iard.quittance.service.SuiviTraitementService;
import fr.novaria.iard.quittance.service.TraitementService;
import java.time.YearMonth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = TraitementInterneController.class, properties = "iard.passerelle.secret=secret-de-test")
@Import(SecuriteConfiguration.class)
class TraitementInterneControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private TraitementService traitements;
    @MockitoBean
    private SuiviTraitementService suivi;

    @Test
    @DisplayName("Le CronJob lance le mois suivant sans préciser de période, et reçoit l'exécution à suivre")
    void lancer() throws Exception {
        // Given
        when(traitements.planifierGeneration(null)).thenReturn(new EtatTraitementDto(7, EtatTraitement.EN_COURS));

        // When
        mvc.perform(en("gestionnaire", post("/interne/traitements/generation")))
                // Then
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.execution").value(7))
                .andExpect(jsonPath("$.etat").value("EN_COURS"));
    }

    @Test
    @DisplayName("Un autre mois est en cours : 422, le CronJob réessaiera")
    void dejaEnCours() throws Exception {
        // Given
        when(traitements.planifierGeneration(YearMonth.of(2027, 1))).thenThrow(TraitementImpossibleException.enCours());

        // When
        mvc.perform(en("gestionnaire", post("/interne/traitements/generation").param("periode", "2027-01")))
                // Then
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TRAITEMENT_EN_COURS"));
    }

    @Test
    @DisplayName("Suivre une exécution jusqu'à sa fin")
    void suivre() throws Exception {
        // Given
        when(suivi.etat(7)).thenReturn(new EtatTraitementDto(8, EtatTraitement.TERMINE));

        // When
        mvc.perform(en("gestionnaire", get("/interne/traitements/7")))
                // Then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.execution").value(8))
                .andExpect(jsonPath("$.etat").value("TERMINE"));
    }

    @Test
    @DisplayName("Sans le secret : 401. Avec le rôle assuré : 403. Rien n'est lancé")
    void acces() throws Exception {
        // When / Then
        mvc.perform(post("/interne/traitements/generation").header(PasserelleAuthenticationFilter.ID, "pirate")
                .header(PasserelleAuthenticationFilter.ROLE, "gestionnaire")).andExpect(status().isUnauthorized());
        mvc.perform(en("assure", post("/interne/traitements/generation"))).andExpect(status().isForbidden());

        // Then
        verifyNoInteractions(traitements);
    }

    private static MockHttpServletRequestBuilder en(String role, MockHttpServletRequestBuilder requete) {
        return requete.header(PasserelleAuthenticationFilter.SECRET, "secret-de-test")
                .header(PasserelleAuthenticationFilter.ID, "cronjob").header(PasserelleAuthenticationFilter.ROLE, role);
    }
}
