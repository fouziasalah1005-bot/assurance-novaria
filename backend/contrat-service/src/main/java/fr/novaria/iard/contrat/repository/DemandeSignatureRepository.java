package fr.novaria.iard.contrat.repository;

import fr.novaria.iard.contrat.entity.DemandeSignature;
import fr.novaria.iard.contrat.enums.StatutDemandeSignature;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DemandeSignatureRepository extends JpaRepository<DemandeSignature, String> {

    Optional<DemandeSignature> findFirstByContratIdAndStatutAndExpireLeAfterOrderByCreeLeDesc(
            UUID contratId, StatutDemandeSignature statut, Instant instant);

    Optional<DemandeSignature> findFirstByContratIdAndStatut(UUID contratId, StatutDemandeSignature statut);

    /** Verrou : deux livraisons simultanées du même webhook ne sont traitées qu'une fois. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DemandeSignature d where d.id = :id")
    Optional<DemandeSignature> verrouiller(String id);
}
