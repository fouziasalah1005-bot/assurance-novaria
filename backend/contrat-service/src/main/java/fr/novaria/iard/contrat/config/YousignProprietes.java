package fr.novaria.iard.contrat.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Accès à Yousign. « url » désigne le simulateur ou la vraie API : le code est le même.
 *
 * @param actif         faux : le contrat se signe avec le code à 6 chiffres de l'application
 * @param urlRetour     adresse des contrats dans l'application, où l'assuré revient après avoir signé
 */
@ConfigurationProperties("iard.yousign")
public record YousignProprietes(boolean actif, URI url, String cleApi, String secretWebhook, String urlRetour) {

    public YousignProprietes {
        if (actif && !(StringUtils.hasText(cleApi) && StringUtils.hasText(secretWebhook))) {
            throw new IllegalStateException(
                    "Yousign est activé sans YOUSIGN_CLE_API ou sans YOUSIGN_SECRET_WEBHOOK");
        }
    }
}
