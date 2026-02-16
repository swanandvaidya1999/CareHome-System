package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when a staff member attempts to perform an action
 * at a time they are not rostered for duty.
 */
public class NotRosteredException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public NotRosteredException(String message) {
        super(message);
    }

    public NotRosteredException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotRosteredException(Throwable cause) {
        super(cause);
    }
}
