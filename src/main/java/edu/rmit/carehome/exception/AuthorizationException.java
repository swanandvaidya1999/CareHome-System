package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when a staff member attempts an action they are not authorized for.
 */
public class AuthorizationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public AuthorizationException(String message) {
        super(message);
    }

    public AuthorizationException(String message, Throwable cause) {
        super(message, cause);
    }

    public AuthorizationException(Throwable cause) {
        super(cause);
    }
}
