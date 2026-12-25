package fr.novaria.iard.sinistre.repository;

import fr.novaria.iard.sinistre.entity.ContratProjete;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratProjeteRepository extends JpaRepository<ContratProjete, UUID> {
}
