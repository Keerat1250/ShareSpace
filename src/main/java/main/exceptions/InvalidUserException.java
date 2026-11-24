package main.exceptions;

/**
 * InvalidUserException
 * Thrown when user credentials, profile attributes, or user identity operations are invalid.
 */
public class InvalidUserException extends Exception {
    public InvalidUserException(String message) {
        super(message);
    }

    public InvalidUserException(String message, Throwable cause) {
        super(message, cause);
    }
}
