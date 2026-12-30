package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @InitBinder
    public void trimStringParams(WebDataBinder binder) {
        // Trim query parameters before Bean Validation checks length and blankness.
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    @ExceptionHandler(SellerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
        SellerProfileNotFoundException ex,
        HttpServletRequest req
    ) {
        return reply(404, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFound(
        ProductNotFoundException ex,
        HttpServletRequest req
    ) {
        return reply(404, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(DuplicateSellerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
        DuplicateSellerProfileEmailException ex,
        HttpServletRequest req
    ) {
        return reply(409, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
        InvalidRequestException ex,
        HttpServletRequest req
    ) {
        return reply(400, ex.getMessage(), req, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
        MethodArgumentNotValidException ex,
        HttpServletRequest req
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return reply(400, "Invalid request body", req, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
        ConstraintViolationException ex,
        HttpServletRequest req
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();
            errors.putIfAbsent(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
        });
        return reply(400, "Invalid parameter", req, errors);
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(
        Exception ex,
        HttpServletRequest req
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            errors.put(mismatch.getName(), "Unexpected parameter type");
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            errors.put(missing.getParameterName(), "Required parameter");
        } else {
            for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof JacksonException json && !json.getPath().isEmpty()) {
                    String field = json.getPath().get(0).getPropertyName();
                    if (field != null) {
                        errors.put(field, "Invalid value");
                    }
                    break;
                }
            }
        }
        return reply(400, "Malformed request", req, errors);
    }

    @ExceptionHandler({
        HttpRequestMethodNotSupportedException.class,
        HttpMediaTypeNotSupportedException.class
    })
    public ResponseEntity<ErrorResponse> handleFrameworkError(
        Exception ex,
        HttpServletRequest req
    ) {
        return framework((org.springframework.web.ErrorResponse) ex, req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest req) {
        if (ex instanceof org.springframework.web.ErrorResponse known) {
            return framework(known, req);
        }
        log.error("Unexpected failure on {}", req.getRequestURI(), ex);
        return reply(500, "Internal server error", req, Map.of());
    }

    private ResponseEntity<ErrorResponse> reply(
        int status,
        String message,
        HttpServletRequest req,
        Map<String, String> errors
    ) {
        return ResponseEntity.status(status)
            .body(new ErrorResponse(status, message, req.getRequestURI(), errors));
    }

    private ResponseEntity<ErrorResponse> framework(
        org.springframework.web.ErrorResponse ex,
        HttpServletRequest req
    ) {
        int status = ex.getStatusCode().value();
        return ResponseEntity.status(status)
            .headers(ex.getHeaders())
            .body(new ErrorResponse(status, ex.getBody().getTitle(), req.getRequestURI(), Map.of()));
    }
}
