package fr.novaria.iard.quittance.repository;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ContratAFacturerRepository extends JpaRepository<ContratAFacturer, UUID> {

    long countByActifTrue();

    /**
     * Page suivante pour le traitement de masse. On repart du dernier identifiant lu, et non d'un numéro de page :
     * un contrat ajouté entre deux pages ne peut ni décaler la lecture ni faire oublier un contrat.
     */
    @Query("""
            select c from ContratAFacturer c
            where c.actif = true and c.dateEffet <= :finPeriode and c.id > :apres
            order by c.id
            """)
    List<ContratAFacturer> aFacturer(LocalDate finPeriode, UUID apres, Limit limite);

    /** Contrats fictifs du test de volume ; un sur 1 000 a volontairement un IBAN incorrect (clé fausse). */
    @Modifying
    @Query(value = """
            insert into contrat_a_facturer (id, numero, assure_id, nom_assure, fractionnement, montant_echeance,
                                            iban, date_effet, actif, charge, maj_le)
            select gen_random_uuid(), 'CHG-' || lpad(cast(base.n + i as text), 7, '0'), 'charge',
                   'Assuré fictif ' || i, (array['MENSUEL','TRIMESTRIEL','SEMESTRIEL','ANNUEL'])[1 + i % 4],
                   15 + i % 60,
                   case when i % 1000 = 0 then 'FR7630006000011234567890188' else 'FR7630006000011234567890189' end,
                   current_date - (i % 700), true, true, now()
            from (select count(*) as n from contrat_a_facturer where charge) base,
                 generate_series(1, cast(:nombre as integer)) i
            """, nativeQuery = true)
    int ajouterContratsFictifs(int nombre);
}
