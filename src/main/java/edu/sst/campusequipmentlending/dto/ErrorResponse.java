package edu.sst.campusequipmentlending.dto;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Uniform JSON error body returned by {@code GlobalExceptionHandler}.
 *
 * @param status  HTTP status code
 * @param message human-readable summary
 * @param path    request path that failed
 * @param errors  field or parameter name to message; empty object for non-field errors
 */
public record ErrorResponse(
        int status,
        String message,
        String path,
        Map<String, String> errors
) {
    public ErrorResponse {
        errors = errors == null ? Map.of() : Collections.unmodifiableMap(new TreeMap<>(errors));
    }
}
