package fr.novaria.iard.contrat.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.contrat.service.ContratService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class QuittanceConsommateurTest {

    @Test
    @DisplayName("Le message Kafka de quittance-service est lu puis confié au service")
    void recevoir() {
        // Given
        ContratService contrats = mock(ContratService.class);
        UUID contratId = UUID.randomUUID();
        ObjectMapper json = JsonMapper.builder().findAndAddModules().build();

        // When
        new QuittanceConsommateur(contrats, new LecteurEvenements(json)).recevoir(new Evenement(UUID.randomUUID(),
                "GARANTIES_SUSPENDUES", "c1", Instant.parse("2026-05-02T09:00:00Z"), null, json.createObjectNode()
                        .put("contratId", contratId.toString()).put("dateTraitement", "2026-05-02")));

        // Then
        ArgumentCaptor<QuittanceEvenement> recu = ArgumentCaptor.forClass(QuittanceEvenement.class);
        verify(contrats).appliquerQuittance(eq("GARANTIES_SUSPENDUES"), recu.capture());
        assertThat(recu.getValue().contratId()).isEqualTo(contratId);
        assertThat(recu.getValue().dateTraitement()).isEqualTo(LocalDate.of(2026, 5, 2));
    }
}
