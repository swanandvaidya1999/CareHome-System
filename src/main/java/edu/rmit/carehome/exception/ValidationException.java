package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when input validation fails, such as
 * invalid user data or malformed requests.
 */
public class ValidationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }

    public ValidationException(Throwable cause) {
        super(cause);
    }
}
