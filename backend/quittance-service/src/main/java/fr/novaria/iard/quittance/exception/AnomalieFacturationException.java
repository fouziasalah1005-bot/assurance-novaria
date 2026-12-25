package fr.novaria.iard.quittance.exception;

/** Anomalie isolée sur un contrat : la ligne est ignorée et tracée, le reste du lot continue. */
public class AnomalieFacturationException extends RuntimeException {

    public AnomalieFacturationException(String numeroContrat) {
        super("Montant d'échéance incorrect sur le contrat " + numeroContrat);
    }
}
