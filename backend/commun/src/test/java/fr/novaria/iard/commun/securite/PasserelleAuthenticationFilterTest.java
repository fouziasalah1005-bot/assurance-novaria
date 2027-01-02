package fr.novaria.iard.commun.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class PasserelleAuthenticationFilterTest {

    private final PasserelleAuthenticationFilter filtre = new PasserelleAuthenticationFilter("secret");

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Les en-têtes de Kong deviennent un objet Authentication")
    void identite() throws Exception {
        // When : la requête porte le secret et l'identité
        Authentication a = filtrer("secret", "id-1", "gestionnaire");

        // Then
        assertThat(a.isAuthenticated()).isTrue();
        assertThat(a.getName()).isEqualTo("id-1");
        assertThat(a.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_GESTIONNAIRE");
        assertThat(a.getPrincipal()).isEqualTo(new Utilisateur("id-1", "Zoé Müller", null, true));
    }

    @Test
    @DisplayName("Sans le secret de la passerelle, les en-têtes sont ignorés")
    void usurpation() throws Exception {
        // When / Then
        assertThat(filtrer(null, "id-1", "gestionnaire")).isNull();
        assertThat(filtrer("autre", "id-1", "gestionnaire")).isNull();
    }

    @Test
    @DisplayName("Sans identifiant, la requête reste anonyme ; sans rôle, aucune autorité")
    void incomplet() throws Exception {
        // When / Then
        assertThat(filtrer("secret", null, "assure")).isNull();
        assertThat(filtrer("secret", "id-1", "").getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Un secret vide empêche le démarrage")
    void secretVide() {
        // When / Then
        assertThatThrownBy(() -> new PasserelleAuthenticationFilter(" ")).isInstanceOf(IllegalStateException.class);
    }

    private Authentication filtrer(String secret, String id, String roles) throws Exception {
        SecurityContextHolder.clearContext();
        MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/api/v1/contrats");
        if (secret != null) {
            requete.addHeader(PasserelleAuthenticationFilter.SECRET, secret);
        }
        if (id != null) {
            requete.addHeader(PasserelleAuthenticationFilter.ID, id);
        }
        requete.addHeader(PasserelleAuthenticationFilter.ROLE, roles);
        requete.addHeader(PasserelleAuthenticationFilter.NOM, "Zo%C3%A9%20M%C3%BCller");
        filtre.doFilter(requete, new MockHttpServletResponse(), new MockFilterChain());
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
