package edu.sst.campusequipmentlending.exception;

import java.util.Map;

/**
 * Raised when the service layer detects invalid data that reached it (for example a value that
 * passed bean validation but cannot be stored, or a direct service call with bad arguments).
 * Mapped to 400.
 */
public class InvalidRequestException extends RuntimeException {

    private final Map<String, String> errors;

    public InvalidRequestException(String message) {
        this(message, Map.of());
    }

    public InvalidRequestException(String field, String fieldMessage) {
        this("Invalid value for " + field + ": " + fieldMessage, Map.of(field, fieldMessage));
    }

    private InvalidRequestException(String message, Map<String, String> errors) {
        super(message);
        this.errors = Map.copyOf(errors);
    }

    /** Field name to message, or an empty map when the problem is not tied to a field. */
    public Map<String, String> getErrors() {
        return errors;
    }
}
