package fr.novaria.iard.commun.repository;

import fr.novaria.iard.commun.entity.MessageSortant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MessageSortantRepository extends JpaRepository<MessageSortant, Long> {

    List<MessageSortant> findTop200ByOrderById();

    /** Un seul relais actif à la fois, même avec plusieurs réplicas : l'ordre des messages est préservé. */
    @Query(value = "select pg_try_advisory_xact_lock(4210)", nativeQuery = true)
    boolean prendreVerrou();
}
