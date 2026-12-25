package fr.novaria.iard.commun.securite;

import java.util.Set;
import org.springframework.security.core.AuthenticatedPrincipal;

/** Utilisateur connecté, tel que la passerelle l'a identifié à partir du jeton Keycloak. */
public record Utilisateur(String id, String nom, String email, boolean gestionnaire) implements AuthenticatedPrincipal {

    public static Utilisateur depuis(String id, String nom, String email, Set<String> roles) {
        return new Utilisateur(id, nom, email, roles.contains("gestionnaire"));
    }

    @Override
    public String getName() {
        return id;
    }

    /** Un assuré n'accède qu'à ses propres dossiers ; un gestionnaire accède à tous. */
    public boolean peutConsulter(String proprietaireId) {
        return gestionnaire || id.equals(proprietaireId);
    }
}
