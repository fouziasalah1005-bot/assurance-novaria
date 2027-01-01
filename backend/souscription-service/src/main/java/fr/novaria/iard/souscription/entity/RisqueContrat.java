package fr.novaria.iard.souscription.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Table « risque_contrat » : ce que l'assuré a déclaré, à jour du dernier avenant. */
@Entity
@Table(name = "risque_contrat")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RisqueContrat {

    @Id
    private UUID contratId;
    private String assureId;
    /** Réponses de l'assuré, au format JSON. */
    @Column(columnDefinition = "text")
    private String demande;
    /** Nombre d'avenants déjà enregistrés. */
    private int avenants;
    @Version
    private long version;
}
