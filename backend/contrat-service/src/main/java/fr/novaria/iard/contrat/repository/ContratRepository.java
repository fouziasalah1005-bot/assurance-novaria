package fr.novaria.iard.contrat.repository;

import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContratRepository extends JpaRepository<Contrat, UUID> {

    Optional<Contrat> findByDevisId(UUID devisId);

    @Query("""
            select c from Contrat c
            where (:assureId is null or c.assureId = :assureId)
              and (:statut is null or c.statut = :statut)
              and (:produit is null or c.produit = :produit)
              and (:texte = '' or lower(c.numero) like concat('%', :texte, '%')
                   or lower(c.nomAssure) like concat('%', :texte, '%')
                   or lower(c.objetAssure) like concat('%', :texte, '%'))
            """)
    Page<Contrat> rechercher(String assureId, StatutContrat statut, Produit produit, String texte, Pageable page);

    @Query("select c from Contrat c where c.dateFin <= :jour and c.statut in (ACTIF, SUSPENDU)")
    List<Contrat> aCloturer(LocalDate jour);

    interface Repartition {
        Produit getProduit();
        StatutContrat getStatut();
        long getNombre();
        BigDecimal getPrimes();
    }

    @Query("""
            select c.produit as produit, c.statut as statut, count(c) as nombre, sum(c.primeTtc) as primes
            from Contrat c group by c.produit, c.statut
            """)
    List<Repartition> repartition();

    @Query(value = "select nextval('seq_contrat')", nativeQuery = true)
    long prochainNumero();
}
