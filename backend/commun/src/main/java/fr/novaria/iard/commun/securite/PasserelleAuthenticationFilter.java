package fr.novaria.iard.commun.securite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Construit l'objet {@link Authentication} à partir des en-têtes ajoutés par Kong, qui a déjà vérifié le jeton.
 * Ces en-têtes ne sont crus que s'ils sont accompagnés du secret partagé avec la passerelle : un appel direct
 * au service, avec un X-User-Id inventé, reste anonyme.
 */
public class PasserelleAuthenticationFilter extends OncePerRequestFilter {

    public static final String SECRET = "X-Gateway-Secret";
    public static final String ID = "X-User-Id";
    public static final String ROLE = "X-User-Role";
    public static final String NOM = "X-User-Name";
    public static final String EMAIL = "X-User-Email";

    private final byte[] secret;
    private final WebAuthenticationDetailsSource details = new WebAuthenticationDetailsSource();

    public PasserelleAuthenticationFilter(String secret) {
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("Le secret partagé avec la passerelle est vide (PASSERELLE_SECRET)");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        if (vientDeLaPasserelle(requete) && StringUtils.hasText(requete.getHeader(ID))) {
            SecurityContext contexte = SecurityContextHolder.createEmptyContext();
            contexte.setAuthentication(authentification(requete));
            SecurityContextHolder.setContext(contexte);
        }
        suite.doFilter(requete, reponse);
    }

    private Authentication authentification(HttpServletRequest requete) {
        Set<String> roles = Arrays.stream(StringUtils.tokenizeToStringArray(requete.getHeader(ROLE), ","))
                .map(r -> r.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        Utilisateur utilisateur = Utilisateur.depuis(requete.getHeader(ID), lire(requete, NOM), lire(requete, EMAIL), roles);
        List<SimpleGrantedAuthority> autorites = roles.stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase(Locale.ROOT))).toList();
        var authentification = UsernamePasswordAuthenticationToken.authenticated(utilisateur, null, autorites);
        authentification.setDetails(details.buildDetails(requete));
        return authentification;
    }

    private boolean vientDeLaPasserelle(HttpServletRequest requete) {
        String recu = requete.getHeader(SECRET);
        // Comparaison à durée constante : le temps de réponse ne renseigne pas sur le secret
        return recu != null && MessageDigest.isEqual(secret, recu.getBytes(StandardCharsets.UTF_8));
    }

    /** Kong encode ces valeurs, car un en-tête HTTP ne transporte pas les accents de façon fiable. */
    private static String lire(HttpServletRequest requete, String nom) {
        String valeur = requete.getHeader(nom);
        return StringUtils.hasText(valeur) ? URLDecoder.decode(valeur, StandardCharsets.UTF_8) : null;
    }
}
