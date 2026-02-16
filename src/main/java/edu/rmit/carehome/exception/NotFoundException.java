package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when a requested entity (e.g. staff, resident, room, or bed)
 * cannot be found in the system.
 */
public class NotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotFoundException(Throwable cause) {
        super(cause);
    }
}
