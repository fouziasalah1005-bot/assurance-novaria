package fr.novaria.iard.contrat.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.json.JsonMapper;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.contrat.service.ContratService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class QuittanceConsommateurTest {

    @Test
    @DisplayName("Le message Kafka de quittance-service est lu puis confié au service")
    void recevoir() {
        ContratService contrats = mock(ContratService.class);
        UUID contratId = UUID.randomUUID();
        new QuittanceConsommateur(contrats, new LecteurEvenements(JsonMapper.builder().findAndAddModules().build()))
                .recevoir("""
                        {"id":"%s","type":"GARANTIES_SUSPENDUES","cle":"c1","date":"2026-05-02T09:00:00Z",
                         "donnees":{"contratId":"%s","dateTraitement":"2026-05-02"}}"""
                        .formatted(UUID.randomUUID(), contratId));

        ArgumentCaptor<QuittanceEvenement> recu = ArgumentCaptor.forClass(QuittanceEvenement.class);
        verify(contrats).appliquerQuittance(eq("GARANTIES_SUSPENDUES"), recu.capture());
        assertThat(recu.getValue().contratId()).isEqualTo(contratId);
        assertThat(recu.getValue().dateTraitement()).isEqualTo(LocalDate.of(2026, 5, 2));
    }
}
