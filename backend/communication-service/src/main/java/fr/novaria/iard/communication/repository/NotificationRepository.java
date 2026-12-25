package fr.novaria.iard.communication.repository;

import fr.novaria.iard.communication.entity.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop30ByDestinataireOrderByCreeLeDescIdDesc(String destinataire);

    @Modifying
    @Query("update Notification n set n.lue = true where n.destinataire = :destinataire and n.lue = false")
    void toutMarquerLu(String destinataire);
}
