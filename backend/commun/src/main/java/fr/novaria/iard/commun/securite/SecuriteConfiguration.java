package fr.novaria.iard.commun.securite;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Kong vérifie le jeton Keycloak ; chaque micro-service contrôle ensuite les rôles et la propriété des dossiers
 * à partir de l'identité reconstruite par {@link PasserelleAuthenticationFilter}.
 */
@Configuration
@EnableMethodSecurity
public class SecuriteConfiguration {

    @Bean
    SecurityFilterChain filtres(HttpSecurity http, @Value("${iard.passerelle.secret}") String secret,
                                @Value("${iard.securite.chemins-publics:}") String[] cheminsPublics,
                                @Value("${iard.securite.roles:ASSURE,GESTIONNAIRE}") String[] roles) throws Exception {
        return http
                // API sans cookie de session : l'identité accompagne chaque requête
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new PasserelleAuthenticationFilter(secret), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/api/v1/*/docs/**", "/swagger-ui/**").permitAll()
                        .requestMatchers(cheminsPublics).permitAll()
                        .anyRequest().hasAnyRole(roles))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((requete, reponse, refus) -> reponse.setStatus(HttpStatus.FORBIDDEN.value())))
                .build();
    }

    /** Aucun compte local : évite que Spring Boot crée un utilisateur par défaut. */
    @Bean
    UserDetailsService aucunCompteLocal() {
        return identifiant -> {
            throw new UsernameNotFoundException("Les comptes sont gérés par Keycloak");
        };
    }
}
