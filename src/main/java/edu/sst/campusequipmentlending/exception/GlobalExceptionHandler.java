package edu.sst.campusequipmentlending.exception;

import edu.sst.campusequipmentlending.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

/**
 * Translates every exception into the uniform {@link ErrorResponse} JSON body.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    static final String VALIDATION_FAILED = "Validation failed";
    static final String INTERNAL_SERVER_ERROR = "Internal server error";

    @ExceptionHandler(LendingDeskProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLendingDeskProfileNotFound(
            LendingDeskProfileNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(EquipmentItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEquipmentItemNotFound(
            EquipmentItemNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateLendingDeskProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateLendingDeskProfileEmail(
            DuplicateLendingDeskProfileEmailException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, ex.getErrors());
    }

    /** {@code @Valid @RequestBody} failures (field and nested element errors). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            put(errors, fieldError.getField(), fieldError.getDefaultMessage());
        }
        for (ObjectError globalError : ex.getBindingResult().getGlobalErrors()) {
            put(errors, globalError.getObjectName(), globalError.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /**
     * Path variable / query parameter constraint failures. Spring MVC's built-in method validation
     * raises {@link HandlerMethodValidationException}; when a handler also has constraint-annotated
     * parameters, its {@code @Valid} body errors are reported here too (as {@link ParameterErrors}).
     * {@link ConstraintViolationException} covers AOP/service-level method validation.
     */
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof HandlerMethodValidationException hmve) {
            for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
                if (result instanceof ParameterErrors parameterErrors) {
                    for (FieldError fieldError : parameterErrors.getFieldErrors()) {
                        put(errors, fieldError.getField(), fieldError.getDefaultMessage());
                    }
                    for (ObjectError globalError : parameterErrors.getGlobalErrors()) {
                        put(errors, parameterName(result.getMethodParameter()), globalError.getDefaultMessage());
                    }
                } else {
                    String name = parameterName(result.getMethodParameter());
                    for (MessageSourceResolvable error : result.getResolvableErrors()) {
                        put(errors, name, error.getDefaultMessage());
                    }
                }
            }
            for (MessageSourceResolvable error : hmve.getCrossParameterValidationResults()) {
                put(errors, "request", error.getDefaultMessage());
            }
        } else if (ex instanceof ConstraintViolationException cve) {
            for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
                put(errors, leafName(violation.getPropertyPath()), violation.getMessage());
            }
        }
        return build(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /** Unreadable/malformed JSON body, wrong parameter type, or missing required parameter. */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        String message;
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            String expected = mismatch.getRequiredType() == null
                    ? "a valid value" : "a valid " + describeType(mismatch.getRequiredType());
            put(errors, mismatch.getName(), "must be " + expected);
            message = "Invalid value for parameter '" + mismatch.getName() + "'";
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            put(errors, missing.getParameterName(), "is required");
            message = "Missing required parameter '" + missing.getParameterName() + "'";
        } else {
            message = "Malformed or unreadable request body";
            String jsonPath = jsonPath(ex);
            if (jsonPath != null) {
                put(errors, jsonPath, "has an invalid value or type");
            }
        }
        log.debug("Rejected malformed request to {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, message, request, errors);
    }

    /**
     * Framework HTTP errors keep their own status (405, 406, 415, 404 for unknown routes, ...)
     * and headers such as {@code Allow} instead of falling through to the 500 catch-all.
     */
    @ExceptionHandler({
            HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class,
            NoResourceFoundException.class,
            NoHandlerFoundException.class,
            ServletRequestBindingException.class,
            ErrorResponseException.class
    })
    public ResponseEntity<ErrorResponse> handleFrameworkHttpError(Exception ex, HttpServletRequest request) {
        org.springframework.web.ErrorResponse framework = (org.springframework.web.ErrorResponse) ex;
        HttpStatusCode status = framework.getStatusCode();
        String message = framework.getBody().getDetail();
        if (message == null || message.isBlank()) {
            HttpStatus resolved = HttpStatus.resolve(status.value());
            message = resolved == null ? "Request failed" : resolved.getReasonPhrase();
        }
        if (status.is5xxServerError()) {
            log.error("Framework error on {}", request.getRequestURI(), ex);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(framework.getHeaders());
        ErrorResponse body = new ErrorResponse(status.value(), message, request.getRequestURI(), Map.of());
        return ResponseEntity.status(status).headers(headers).body(body);
    }

    /** Anything unexpected: log the cause server-side and return a safe, generic 500. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR, request, Map.of());
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatus status, String message,
                                                       HttpServletRequest request, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }

    /** Adds a message, joining multiple messages for the same key with "; ". */
    private static void put(Map<String, String> errors, String key, String message) {
        String safeKey = key == null || key.isBlank() ? "request" : key;
        String safeMessage = message == null ? "is invalid" : message;
        errors.merge(safeKey, safeMessage,
                (existing, added) -> existing.contains(added) ? existing : existing + "; " + added);
    }

    private static String parameterName(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        String name = parameter.getParameterName();
        return name == null ? "arg" + parameter.getParameterIndex() : name;
    }

    private static String leafName(Path path) {
        String leaf = null;
        for (Path.Node node : path) {
            if (node.getName() != null) {
                leaf = node.getName();
            }
        }
        return leaf == null ? path.toString() : leaf;
    }

    private static String describeType(Class<?> type) {
        if (Number.class.isAssignableFrom(type) || type == int.class || type == long.class) {
            return "integer";
        }
        return type.getSimpleName();
    }

    /** JSON property path (e.g. {@code ownerId}, {@code categories[2]}) of a Jackson binding error. */
    private static String jsonPath(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
                StringBuilder path = new StringBuilder();
                for (JacksonException.Reference ref : jackson.getPath()) {
                    if (ref.getPropertyName() != null) {
                        if (!path.isEmpty()) {
                            path.append('.');
                        }
                        path.append(ref.getPropertyName());
                    } else if (ref.getIndex() >= 0) {
                        path.append('[').append(ref.getIndex()).append(']');
                    }
                }
                return path.isEmpty() ? null : path.toString();
            }
        }
        return null;
    }
}
