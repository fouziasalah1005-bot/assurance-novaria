package fr.novaria.iard.sinistre.repository;

import fr.novaria.iard.sinistre.entity.Sinistre;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SinistreRepository extends JpaRepository<Sinistre, UUID> {

    @Query("""
            select s from Sinistre s
            where (:assureId is null or s.assureId = :assureId)
              and (:statut is null or s.statut = :statut)
              and (:texte = '' or lower(s.numero) like concat('%', :texte, '%')
                   or lower(s.nomAssure) like concat('%', :texte, '%')
                   or lower(s.numeroContrat) like concat('%', :texte, '%'))
            """)
    Page<Sinistre> rechercher(String assureId, StatutSinistre statut, String texte, Pageable page);

    interface Repartition {
        StatutSinistre getStatut();
        long getNombre();
        BigDecimal getIndemnites();
    }

    @Query("""
            select s.statut as statut, count(s) as nombre, coalesce(sum(s.montantIndemnise), 0) as indemnites
            from Sinistre s group by s.statut
            """)
    List<Repartition> repartition();

    @Query(value = "select nextval('seq_sinistre')", nativeQuery = true)
    long prochainNumero();
}
