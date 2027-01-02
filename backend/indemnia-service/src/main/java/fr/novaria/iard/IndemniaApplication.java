package fr.novaria.iard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Indemnia, application des gestionnaires de sinistres. Placée à cette racine pour prendre en compte le module commun. */
@SpringBootApplication
public class IndemniaApplication {

    public static void main(String[] args) {
        SpringApplication.run(IndemniaApplication.class, args);
    }
}
