package fr.novaria.iard.contrat.repository;

import fr.novaria.iard.contrat.entity.Avenant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvenantRepository extends JpaRepository<Avenant, UUID> {

    List<Avenant> findByContratIdOrderByRangDesc(UUID contratId);

    int countByContratId(UUID contratId);
}
