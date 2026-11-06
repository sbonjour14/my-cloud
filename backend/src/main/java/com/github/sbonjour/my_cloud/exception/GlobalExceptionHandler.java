package com.github.sbonjour.my_cloud.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global exception handler for the application.
 *
 * This class handles various exceptions thrown by the application and
 * returns appropriate HTTP responses with error details. It provides
 * centralized exception handling for REST controllers.
 *
 * Every error response has the same JSON body: {@code timestamp},
 * {@code status},
 * {@code error} (the HTTP reason phrase) and {@code message}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles an username that is already used by another account.
     *
     * @param ex the exception thrown during registration
     * @return a ResponseEntity containing the error details and HTTP status 409
     */
    @ExceptionHandler(UsernameAlreadyUsedException.class)
    public ResponseEntity<Map<String, Object>> handleEmailAlreadyUsed(UsernameAlreadyUsedException ex) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Handles unexpected server-side failures, such as an error while reading,
     * writing or moving a file.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 500
     */
    @ExceptionHandler(InternalServerErrorException.class)
    public ResponseEntity<Map<String, Object>> handleInternalServerError(InternalServerErrorException ex) {
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    /**
     * Handles a login attempt with an invalid username or password.
     *
     * @param ex the exception thrown during login
     * @return a ResponseEntity containing the error details and HTTP status 401
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(InvalidCredentialsException ex) {
        return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /**
     * Handles invalid input, such as a malformed header or a password that
     * does not respect the rules.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 400
     */
    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidInput(InvalidInputException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Handles an uploaded file whose type is not supported.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 400
     */
    @ExceptionHandler(InvalidFileTypeException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidFileType(InvalidFileTypeException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Handles a resource that does not exist or does not belong to the user.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 404
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles a conflict with the current state of a resource, such as an
     * album name that already exists.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 409
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Handles an access denied error raised while processing a controller method.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /**
     * Handles a requested byte range that cannot be satisfied.
     *
     * @param ex the exception thrown
     * @return a ResponseEntity containing the error details and HTTP status 416
     */
    @ExceptionHandler(RangeNotSatisfiableException.class)
    public ResponseEntity<Map<String, Object>> handleRangeNotSatisfiable(RangeNotSatisfiableException ex) {
        return buildResponse(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, ex.getMessage());
    }

    /**
     * Handles validation errors for method arguments.
     *
     * This method captures MethodArgumentNotValidException, which occurs
     * when validation on an argument annotated with @Valid fails. It extracts
     * the field errors and constructs a detailed error message.
     *
     * @param ex the MethodArgumentNotValidException thrown during validation
     * @return a ResponseEntity containing the error details and HTTP status 400
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ":" + field.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Builds the standard error response.
     *
     * @param status  the HTTP status of the response
     * @param message the error message
     * @return a ResponseEntity whose body contains the timestamp, the status code,
     *         the reason phrase and the message
     */
    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        Map<String, Object> body = Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message);
        return ResponseEntity.status(status).body(body);
    }
}