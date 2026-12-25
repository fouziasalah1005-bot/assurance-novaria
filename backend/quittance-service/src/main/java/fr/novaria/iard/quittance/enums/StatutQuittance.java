package fr.novaria.iard.quittance.enums;

/** Procédure d'impayé : échéance + 10 j : mise en demeure ; + 30 j : suspension ; + 10 j : résiliation. */
public enum StatutQuittance {
    EMISE, MISE_EN_DEMEURE, GARANTIES_SUSPENDUES, RESILIATION, PAYEE, ANNULEE
}
