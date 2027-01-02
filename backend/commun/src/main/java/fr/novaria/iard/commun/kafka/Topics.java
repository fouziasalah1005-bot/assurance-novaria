package fr.novaria.iard.commun.kafka;

public final class Topics {

    public static final String CONTRATS = "iard.contrats";
    public static final String SINISTRES = "iard.sinistres";
    /** Réponses d'Indemnia, l'application de gestion des sinistres. */
    public static final String DECISIONS = "indemnia.decisions";
    public static final String QUITTANCES = "iard.quittances";
    public static final String NOTIFICATIONS = "iard.notifications";

    private Topics() {
    }
}
