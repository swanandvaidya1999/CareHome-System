package edu.rmit.carehome.exception;

import java.io.Serial;

/**
 * Thrown when a staff member's shift assignment violates
 * business rules or regulatory compliance.
 */
public class ShiftRuleViolationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ShiftRuleViolationException(String message) {
        super(message);
    }

    public ShiftRuleViolationException(String message, Throwable cause) {
        super(message, cause);
    }

    public ShiftRuleViolationException(Throwable cause) {
        super(cause);
    }
}
