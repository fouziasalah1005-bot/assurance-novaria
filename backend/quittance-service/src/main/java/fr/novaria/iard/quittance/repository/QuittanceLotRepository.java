package fr.novaria.iard.quittance.repository;

import fr.novaria.iard.quittance.entity.Quittance;
import java.sql.Date;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Insertion par lots, en JDBC : JPA enverrait une requête par ligne sur un traitement de masse. */
@Repository
@RequiredArgsConstructor
public class QuittanceLotRepository {

    private static final String INSERTION = """
            insert into quittance (id, numero, contrat_id, numero_contrat, assure_id, nom_assure, periode_debut,
                                   periode_fin, date_echeance, montant, statut, charge)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            on conflict (contrat_id, periode_debut) do nothing""";

    private final JdbcTemplate jdbc;

    /** Renvoie les quittances réellement créées : une période déjà facturée est ignorée par la base. */
    public List<Quittance> insererNouvelles(List<Quittance> quittances) {
        int[] resultat = jdbc.batchUpdate(INSERTION, quittances.stream().map(q -> new Object[]{q.getId(),
                q.getNumero(), q.getContratId(), q.getNumeroContrat(), q.getAssureId(), q.getNomAssure(),
                Date.valueOf(q.getPeriodeDebut()), Date.valueOf(q.getPeriodeFin()), Date.valueOf(q.getDateEcheance()),
                q.getMontant(), q.getStatut().name(), q.isCharge()}).toList());
        return IntStream.range(0, resultat.length).filter(i -> resultat[i] > 0).mapToObj(quittances::get).toList();
    }
}
