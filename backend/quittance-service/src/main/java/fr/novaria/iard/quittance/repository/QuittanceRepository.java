package fr.novaria.iard.quittance.repository;

import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuittanceRepository extends JpaRepository<Quittance, UUID> {

    @Query("""
            select q from Quittance q
            where (:assureId is null or q.assureId = :assureId)
              and (:statut is null or q.statut = :statut)
              and (:charge = true or q.charge = false)
              and (:texte = '' or lower(q.numero) like concat('%', :texte, '%')
                   or lower(q.nomAssure) like concat('%', :texte, '%')
                   or lower(q.numeroContrat) like concat('%', :texte, '%'))
            """)
    Page<Quittance> rechercher(String assureId, StatutQuittance statut, boolean charge, String texte, Pageable page);

    List<Quittance> findByContratId(UUID contratId);

    boolean existsByContratIdAndStatut(UUID contratId, StatutQuittance statut);

    /** Dossiers réels en cours de recouvrement ; le portefeuille de charge n'est pas relancé. */
    @Query("""
            select q.id from Quittance q
            where q.charge = false and q.dateEcheance < :avant
              and q.statut in (EMISE, MISE_EN_DEMEURE, GARANTIES_SUSPENDUES)
            order by q.dateEcheance
            """)
    List<UUID> aRelancer(LocalDate avant);

    @Query("""
            select coalesce(sum(q.montant), 0) from Quittance q
            where q.periodeDebut >= :debut and q.periodeDebut < :finExclue
            """)
    BigDecimal montantTotal(LocalDate debut, LocalDate finExclue);

    interface Repartition {
        StatutQuittance getStatut();
        long getNombre();
        BigDecimal getMontant();
    }

    @Query("""
            select q.statut as statut, count(q) as nombre, sum(q.montant) as montant
            from Quittance q where q.charge = false group by q.statut
            """)
    List<Repartition> repartition();
}
