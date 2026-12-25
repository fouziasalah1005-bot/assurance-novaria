package fr.novaria.iard.contrat.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Code à usage unique : seule son empreinte BCrypt est conservée. */
@Entity
@Table(name = "code_signature")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CodeSignature {

    @Id
    private UUID contratId;
    private String empreinte;
    private Instant expireLe;
    private int tentatives;
}
