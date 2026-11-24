package main.exceptions;

/**
 * InvalidResourceException
 * Thrown when resource specifications, categories, or quantities are malformed or not found.
 */
public class InvalidResourceException extends Exception {
    public InvalidResourceException(String message) {
        super(message);
    }

    public InvalidResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
