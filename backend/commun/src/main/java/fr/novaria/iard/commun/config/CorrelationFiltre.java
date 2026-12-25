package fr.novaria.iard.commun.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Identifiant de corrélation : suit une requête dans les logs (Kibana) et dans les évènements Kafka. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFiltre extends OncePerRequestFilter {

    public static final String CLE = "correlationId";
    public static final String ENTETE = "X-Correlation-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        String recu = requete.getHeader(ENTETE);
        // Valeur fournie par le client : on n'accepte qu'un format sûr (pas d'injection dans les logs)
        String id = recu != null && recu.matches("[A-Za-z0-9-]{8,64}") ? recu : UUID.randomUUID().toString();
        MDC.put(CLE, id);
        reponse.setHeader(ENTETE, id);
        try {
            suite.doFilter(requete, reponse);
        } finally {
            MDC.remove(CLE);
        }
    }
}
