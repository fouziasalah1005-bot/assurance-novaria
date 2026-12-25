package fr.novaria.iard.communication.repository;

import fr.novaria.iard.communication.entity.EvenementJournal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JournalRepository extends JpaRepository<EvenementJournal, UUID> {

    @Query("select e from EvenementJournal e where (:topic is null or e.topic = :topic) order by e.emisLe desc")
    List<EvenementJournal> derniers(String topic, Limit limite);
}
