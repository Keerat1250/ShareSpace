package main.exceptions;

/**
 * BookingException
 * Thrown when an illegal booking state transition occurs or eligibility checks fail.
 */
public class BookingException extends Exception {
    public BookingException(String message) {
        super(message);
    }

    public BookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
