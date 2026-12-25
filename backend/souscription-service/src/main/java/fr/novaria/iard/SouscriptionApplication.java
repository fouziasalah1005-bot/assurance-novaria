package fr.novaria.iard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Placée à la racine « fr.novaria.iard » : le module commun est ainsi pris en compte par le scan Spring. */
@SpringBootApplication
public class SouscriptionApplication {

    public static void main(String[] args) {
        SpringApplication.run(SouscriptionApplication.class, args);
    }
}
