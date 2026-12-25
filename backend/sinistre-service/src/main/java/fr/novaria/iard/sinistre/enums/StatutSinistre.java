package fr.novaria.iard.sinistre.enums;

import java.util.Set;

/** Machine à états de l'instruction. */
public enum StatutSinistre {
    DECLARE, EN_INSTRUCTION, EXPERTISE, ACCEPTE, REFUSE, INDEMNISE;

    public Set<StatutSinistre> suivants() {
        return switch (this) {
            case DECLARE -> Set.of(EN_INSTRUCTION);
            case EN_INSTRUCTION -> Set.of(EXPERTISE, ACCEPTE, REFUSE);
            case EXPERTISE -> Set.of(ACCEPTE, REFUSE);
            case ACCEPTE -> Set.of(INDEMNISE);
            case REFUSE, INDEMNISE -> Set.of();
        };
    }
}
