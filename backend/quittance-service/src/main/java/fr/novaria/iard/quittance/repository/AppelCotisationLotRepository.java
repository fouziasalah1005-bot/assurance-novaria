package fr.novaria.iard.quittance.repository;

import fr.novaria.iard.quittance.entity.AppelCotisation;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Insertion par lots des appels de cotisation, en JDBC. */
@Repository
@RequiredArgsConstructor
public class AppelCotisationLotRepository {

    private static final String INSERTION = """
            insert into appel_cotisation (quittance_id, objet, montant, a_payer_avant, genere_le)
            values (?, ?, ?, ?, ?)""";

    private final JdbcTemplate jdbc;

    public void inserer(List<AppelCotisation> appels) {
        jdbc.batchUpdate(INSERTION, appels.stream().map(a -> new Object[]{a.getQuittanceId(), a.getObjet(),
                a.getMontant(), Date.valueOf(a.getAPayerAvant()), Timestamp.from(a.getGenereLe())}).toList());
    }
}
