package fr.novaria.iard.quittance.enums;

/** Incident provoqué volontairement pour la démonstration. */
public enum IncidentSimule {
    AUCUN,
    /** Verrou en base : disparaît au deuxième essai (retry). */
    ERREUR_PASSAGERE,
    /** Erreur définitive : le traitement échoue et doit être repris. */
    PANNE
}
