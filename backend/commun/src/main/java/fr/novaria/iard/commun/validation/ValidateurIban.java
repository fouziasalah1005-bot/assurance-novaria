package fr.novaria.iard.commun.validation;

import java.math.BigInteger;
import java.util.stream.Collectors;

/** Contrôle de la clé d'un IBAN (ISO 13616, modulo 97). */
public final class ValidateurIban {

    private ValidateurIban() {
    }

    public static boolean estValide(String iban) {
        if (!iban.matches("[A-Z]{2}\\d{2}[A-Z0-9]{11,30}") || iban.startsWith("FR") && iban.length() != 27) {
            return false;
        }
        String chiffres = (iban.substring(4) + iban.substring(0, 4)).chars()
                .mapToObj(c -> String.valueOf(Character.getNumericValue(c)))
                .collect(Collectors.joining());
        return new BigInteger(chiffres).mod(BigInteger.valueOf(97)).intValue() == 1;
    }
}
