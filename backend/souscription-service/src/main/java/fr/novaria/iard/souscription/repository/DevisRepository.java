package fr.novaria.iard.souscription.repository;

import fr.novaria.iard.souscription.entity.Devis;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DevisRepository extends JpaRepository<Devis, UUID> {

    List<Devis> findTop20ByAssureIdOrderByCreeLeDescReferenceDesc(String assureId);

    Optional<Devis> findByContratId(UUID contratId);

    /** Verrou : deux souscriptions simultanées du même devis passent l'une après l'autre. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Devis d where d.id = :id")
    Optional<Devis> verrouiller(UUID id);

    @Query(value = "select nextval('seq_devis')", nativeQuery = true)
    long prochainNumero();
}
