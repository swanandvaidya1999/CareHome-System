package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when attempting to assign a resident to a bed
 * that is already occupied.
 */
public class BedOccupiedException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public BedOccupiedException(String message) {
        super(message);
    }

    public BedOccupiedException(String message, Throwable cause) {
        super(message, cause);
    }

    public BedOccupiedException(Throwable cause) {
        super(cause);
    }
}
