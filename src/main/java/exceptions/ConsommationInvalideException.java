package exceptions;

/**
 * Exception métier levée lorsqu'une consommation est invalide :
 * quantité nulle, négative ou non numérique, période invalide, doublon mensuel,
 * abonné ou abonnement inactif, ou tentative de modification d'une consommation déjà payée.
 */
public class ConsommationInvalideException extends Exception {

    public ConsommationInvalideException() {
        super("Consommation invalide.");
    }

    public ConsommationInvalideException(String message) {
        super(message);
    }

    public ConsommationInvalideException(String message, Throwable cause) {
        super(message, cause);
    }
}
