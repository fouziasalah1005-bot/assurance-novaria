package fr.novaria.iard.commun.exception;

/** Message Kafka non conforme : inutile de réessayer, il est mis à l'écart dans le topic .DLT. */
public class MessageIllisibleException extends RuntimeException {

    public MessageIllisibleException(Throwable cause) {
        super("Message Kafka illisible", cause);
    }
}
