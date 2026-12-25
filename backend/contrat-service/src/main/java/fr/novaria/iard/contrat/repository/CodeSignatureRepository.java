package fr.novaria.iard.contrat.repository;

import fr.novaria.iard.contrat.entity.CodeSignature;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CodeSignatureRepository extends JpaRepository<CodeSignature, UUID> {

    /** Verrou : des essais simultanés ne peuvent pas contourner la limite de 3 tentatives. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CodeSignature c where c.contratId = :id")
    Optional<CodeSignature> verrouiller(UUID id);
}
