package fr.novaria.iard.quittance.exception;

/** Anomalie isolée sur un contrat : la ligne est ignorée et tracée, le reste du lot continue. */
public class AnomalieFacturationException extends RuntimeException {

    private AnomalieFacturationException(String message) {
        super(message);
    }

    public static AnomalieFacturationException montantIncorrect(String numeroContrat) {
        return new AnomalieFacturationException("Montant d'échéance incorrect sur le contrat " + numeroContrat);
    }

    /** L'IBAN n'est pas repris dans le message : il finirait dans les logs. */
    public static AnomalieFacturationException ibanIncorrect(String numeroContrat) {
        return new AnomalieFacturationException("IBAN incorrect sur le contrat " + numeroContrat);
    }
}
