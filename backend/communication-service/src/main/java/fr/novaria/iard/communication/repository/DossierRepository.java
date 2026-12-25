package fr.novaria.iard.communication.repository;

import fr.novaria.iard.communication.entity.Dossier;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DossierRepository extends JpaRepository<Dossier, String> {

    List<Dossier> findByAssureIdAndNatureOrderByMajLeDesc(String assureId, String nature);
}
