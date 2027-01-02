package fr.novaria.iard.contrat.service;

import static org.assertj.core.api.Assertions.assertThat;

import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.Fractionnement;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PdfContratServiceTest {

    @Test
    @DisplayName("Le PDF contient les conditions du contrat et le bloc de l'assureur, accents compris, et accepte tout alphabet")
    void generer() throws IOException {
        // Given : un nom que les polices standard d'un PDF ne savent pas écrire
        Contrat contrat = Contrat.builder().numero("CTR-2026-01001").nomAssure("Zoë Łukasz").objetAssure("Appartement de 45 m²")
                .libelleFormule("Intégral").garanties("VOL,DEGAT_DES_EAUX").fractionnement(Fractionnement.MENSUEL)
                .primeTtc(new BigDecimal("245.64")).montantEcheance(new BigDecimal("20.47")).franchise(new BigDecimal("200"))
                .ibanFin("0189").dateEffet(LocalDate.of(2026, 3, 2)).build();

        // When
        byte[] pdf = new PdfContratService().generer(contrat);

        // Then
        try (var document = Loader.loadPDF(pdf)) {
            assertThat(new PDFTextStripper().getText(document)).contains("CTR-2026-01001", "Zoë", "Appartement de 45 m²",
                    "Intégral", "245.64 €", "02/03/2026", "degat des eaux", "IBAN terminant par 0189",
                    "Signature de l'assuré :", "Pour l'assureur :", "Hélène Marchand, directrice générale",
                    "Signé électroniquement");
        }
    }
}
