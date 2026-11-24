package main.exceptions;

/**
 * DuplicateRecordException
 * Thrown when attempting to register an existing email, duplicate resource code, or conflicting record.
 */
public class DuplicateRecordException extends Exception {
    public DuplicateRecordException(String message) {
        super(message);
    }

    public DuplicateRecordException(String message, Throwable cause) {
        super(message, cause);
    }
}
