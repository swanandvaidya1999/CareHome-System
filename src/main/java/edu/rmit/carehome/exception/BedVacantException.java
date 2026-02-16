package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when attempting to access or remove a resident
 * from a bed that is already vacant.
 */
public class BedVacantException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public BedVacantException(String message) {
        super(message);
    }

    public BedVacantException(String message, Throwable cause) {
        super(message, cause);
    }

    public BedVacantException(Throwable cause) {
        super(cause);
    }
}
