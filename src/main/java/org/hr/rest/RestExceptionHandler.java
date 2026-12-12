package org.hr.rest;

import org.hr.domain.common.AccessDeniedBusinessException;
import org.hr.domain.common.BusinessValidationException;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.common.EntityNotFoundException;
import org.hr.rest.dto.RestResponses.ApiErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;

/** Traduce exceptiile de domeniu si persistenta in raspunsuri HTTP REST structurate. */
@RestControllerAdvice
public class RestExceptionHandler {

    private static ResponseEntity<ApiErrorResponse> respond(HttpStatus status, String message, Set<String> violations) {
        return ResponseEntity.status(status).body(
                new ApiErrorResponse(status.value(), status.getReasonPhrase(), message, violations, Instant.now()));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(EntityNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), Set.of());
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(BusinessValidationException ex) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getViolations());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleSpringValidation(MethodArgumentNotValidException ex) {
        Set<String> violations = new TreeSet<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> violations.add(err.getField() + ": " + err.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), violations);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), Set.of());
    }

    @ExceptionHandler(AccessDeniedBusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedBusinessException ex) {
        return respond(HttpStatus.FORBIDDEN, ex.getMessage(), Set.of());
    }

    @ExceptionHandler({ConcurrentUpdateException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(Exception ex) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), Set.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        return respond(HttpStatus.CONFLICT, ex.getMostSpecificCause().getMessage(), Set.of());
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupported(UnsupportedOperationException ex) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage(), Set.of());
    }
}
