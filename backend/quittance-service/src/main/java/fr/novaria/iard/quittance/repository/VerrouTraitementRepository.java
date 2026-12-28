package fr.novaria.iard.quittance.repository;

import fr.novaria.iard.quittance.entity.VerrouTraitement;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface VerrouTraitementRepository extends Repository<VerrouTraitement, String> {

    /**
     * Une seule requête, donc atomique : si deux pods la lancent en même temps, un seul obtient 1, l'autre 0.
     * L'heure est celle de la base, la même pour tous les pods.
     */
    @Transactional
    @Modifying
    @Query(value = """
            insert into verrou_traitement (traitement, detenteur, expire_le)
            values (:traitement, :detenteur, now() + make_interval(secs => :secondes))
            on conflict (traitement) do update
                set detenteur = excluded.detenteur, expire_le = excluded.expire_le
                where verrou_traitement.expire_le < now()
            """, nativeQuery = true)
    int prendre(String traitement, UUID detenteur, int secondes);

    @Transactional
    @Modifying
    @Query("delete from VerrouTraitement v where v.traitement = :traitement and v.detenteur = :detenteur")
    void liberer(String traitement, UUID detenteur);
}
