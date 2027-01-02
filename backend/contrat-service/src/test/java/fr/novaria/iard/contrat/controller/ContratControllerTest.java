package fr.novaria.iard.contrat.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.commun.securite.SecuriteConfiguration;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.dto.ContratDto;
import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.service.ContratService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Couche web seule : URL, statuts HTTP, validation, JSON et rôles. Le service est un mock, il n'y a pas de base.
 * La sécurité est une @Configuration : @WebMvcTest ne la charge pas d'elle-même, d'où le @Import.
 */
@WebMvcTest(controllers = ContratController.class, properties = "iard.passerelle.secret=secret-de-test")
@Import(SecuriteConfiguration.class)
class ContratControllerTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ContratService service;

    @Test
    @DisplayName("Consulter un contrat : 200, et l'identité transmise au service est celle de l'appelant")
    void consulter() throws Exception {
        // Given
        when(service.consulter(eq(ID), any())).thenReturn(contrat());

        // When
        mvc.perform(en("claire", "assure", get("/api/v1/contrats/{id}", ID)))
                // Then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("CTR-1"))
                .andExpect(jsonPath("$.statut").value("ACTIF"))
                .andExpect(jsonPath("$.dateEffet").value("2026-01-01"));

        verify(service).consulter(ID, new Utilisateur("claire", null, null, false));
    }

    @Test
    @DisplayName("Contrat introuvable : 404 au format Problem Details")
    void introuvable() throws Exception {
        // Given
        when(service.consulter(eq(ID), any())).thenThrow(new RessourceIntrouvableException("Contrat", ID));

        // When
        mvc.perform(en("claire", "assure", get("/api/v1/contrats/{id}", ID)))
                // Then
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTROUVABLE"));
    }

    @Test
    @DisplayName("Règle de gestion refusée par le service : 422 avec son code")
    void regleMetier() throws Exception {
        // Given
        when(service.resilier(eq(ID), any()))
                .thenThrow(new ActionContratImpossibleException("RESILIATION_IMPOSSIBLE", "Trop tôt"));

        // When
        mvc.perform(en("claire", "assure", post("/api/v1/contrats/{id}/resiliations", ID)))
                // Then
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RESILIATION_IMPOSSIBLE"))
                .andExpect(jsonPath("$.detail").value("Trop tôt"));
    }

    @Test
    @DisplayName("Code de signature mal formé : 400, et le service n'est jamais appelé")
    void validation() throws Exception {
        // When : un code à 2 chiffres au lieu de 6
        mvc.perform(en("claire", "assure", post("/api/v1/contrats/{id}/signatures", ID))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"12\"}"))
                // Then
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.champs.code").exists());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Sans identité : 401. Avec un rôle insuffisant : 403")
    void securite() throws Exception {
        // When / Then
        mvc.perform(get("/api/v1/contrats/{id}", ID)).andExpect(status().isUnauthorized());
        mvc.perform(en("claire", "assure", get("/api/v1/contrats/indicateurs"))).andExpect(status().isForbidden());
        mvc.perform(en("sophie", "gestionnaire", post("/api/v1/contrats/{id}/renonciations", ID)))
                .andExpect(status().isForbidden());

        // Then : le service n'est jamais appelé
        verifyNoInteractions(service);
    }

    /** Mêmes en-têtes que ceux ajoutés par Kong après vérification du jeton. */
    private static MockHttpServletRequestBuilder en(String id, String role, MockHttpServletRequestBuilder requete) {
        return requete.header(PasserelleAuthenticationFilter.SECRET, "secret-de-test")
                .header(PasserelleAuthenticationFilter.ID, id).header(PasserelleAuthenticationFilter.ROLE, role);
    }

    private static ContratDto contrat() {
        return new ContratDto(ID, "CTR-1", "claire", "Claire Martin", Produit.HABITATION, "CONFORT", "Confort",
                Fractionnement.MENSUEL, "Appartement", Set.of("VOL"), new BigDecimal("245.64"), new BigDecimal("20.47"),
                new BigDecimal("200"), "0189", LocalDate.of(2026, 1, 1), null, null, StatutContrat.ACTIF, null, null,
                null, null, false, false, null, false, false, true);
    }
}
