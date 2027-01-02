package fr.novaria.iard.indemnia.repository;

import fr.novaria.iard.indemnia.entity.Dossier;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DossierRepository extends JpaRepository<Dossier, UUID> {

    @Query("""
            select d from Dossier d
            where (:statut is null or d.statut = :statut)
              and (:texte = '' or lower(d.numero) like concat('%', :texte, '%')
                   or lower(d.nomAssure) like concat('%', :texte, '%')
                   or lower(d.numeroContrat) like concat('%', :texte, '%'))
            """)
    Page<Dossier> rechercher(StatutDossier statut, String texte, Pageable page);

    interface Repartition {
        StatutDossier getStatut();

        long getNombre();

        BigDecimal getIndemnites();
    }

    @Query("""
            select d.statut as statut, count(d) as nombre, coalesce(sum(d.montantIndemnise), 0) as indemnites
            from Dossier d group by d.statut
            """)
    List<Repartition> repartition();
}
