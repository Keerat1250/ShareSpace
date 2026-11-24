package main.exceptions;

/**
 * ResourceUnavailableException
 * Thrown when an item is currently out of stock, undergoing maintenance, or already reserved.
 */
public class ResourceUnavailableException extends Exception {
    public ResourceUnavailableException(String message) {
        super(message);
    }

    public ResourceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
