package fr.novaria.iard.commun.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI documentation(@Value("${iard.api.titre}") String titre, @Value("${iard.api.description}") String description) {
        return new OpenAPI()
                .info(new Info().title(titre).description(description).version("1.0"))
                // Même origine que la passerelle : « Try it out » fonctionne depuis Swagger UI
                .servers(List.of(new Server().url("/").description("Passerelle")))
                .components(new Components().addSecuritySchemes("jeton", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Jeton d'accès OpenID Connect émis par Keycloak")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"));
    }
}
