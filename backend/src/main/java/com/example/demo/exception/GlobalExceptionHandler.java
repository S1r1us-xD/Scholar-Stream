package com.example.demo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PaperNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(PaperNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", ex.getMessage() == null ? "not found" : ex.getMessage()));
    }
    @ExceptionHandler(PaperConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(PaperConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", ex.getMessage() == null ? "conflict" : ex.getMessage()));
    }

    // NOTE: this must be handled BEFORE the generic Exception handler below.
    // Method security (@PreAuthorize) throws AccessDeniedException from inside
    // the controller proxy, and the blanket Exception handler was converting a
    // 403 "Access Denied" into a misleading 500 — which the frontend displayed
    // as "Paper-specific failure during paper load".
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "You do not have permission to perform this action"));
    }

    // Bean validation on @Valid @RequestBody payloads (e.g. PaperDTO title).
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleMethodArgumentNotValid(
            org.springframework.web.bind.MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getDefaultMessage())
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse("Validation failed");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
    }

    // Programmatic validation thrown by the service layer (create without title).
    @ExceptionHandler(jakarta.validation.ValidationException.class)
    public ResponseEntity<Map<String, String>> handleValidationException(
            jakarta.validation.ValidationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", ex.getMessage() == null ? "Validation failed" : ex.getMessage()));
    }

    // Wrong email/username or password must be a 401, not a 500. Without this
    // handler the generic Exception handler below reported every bad login as
    // "server error", which misled users into thinking the backend was down.
    @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(
            org.springframework.security.authentication.BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Login failed. Please check your credentials."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", ex.getMessage() == null ? "error" : ex.getMessage()));
    }
}

