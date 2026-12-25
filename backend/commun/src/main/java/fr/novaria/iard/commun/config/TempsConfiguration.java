package fr.novaria.iard.commun.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Horloge injectée : les règles de délai (14 jours, 2 jours ouvrés…) se testent à date fixe. */
@Configuration
@EnableScheduling
public class TempsConfiguration {

    @Bean
    Clock horloge() {
        return Clock.system(ZoneId.of("Europe/Paris"));
    }
}
