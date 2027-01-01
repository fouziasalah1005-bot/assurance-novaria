package fr.novaria.iard.souscription.repository;

import fr.novaria.iard.souscription.entity.RisqueContrat;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RisqueContratRepository extends JpaRepository<RisqueContrat, UUID> {
}
