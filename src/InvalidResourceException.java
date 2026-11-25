/**
 * Thrown when a resource operation or inventory rule fails.
 */
public class InvalidResourceException extends Exception {
    public InvalidResourceException(String message) {
        super(message);
    }

    public InvalidResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
