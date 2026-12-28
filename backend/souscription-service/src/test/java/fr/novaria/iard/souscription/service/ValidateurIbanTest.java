package fr.novaria.iard.souscription.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidateurIbanTest {

    @ParameterizedTest
    @ValueSource(strings = {"FR7630006000011234567890188", "FR763000600001123456789018", "ABC", ""})
    void ibanInvalide(String iban) {
        // When / Then
        assertThat(ValidateurIban.estValide(iban)).isFalse();
    }

    @Test
    void ibanValide() {
        // When / Then
        assertThat(ValidateurIban.estValide("FR7630006000011234567890189")).isTrue();
    }
}
