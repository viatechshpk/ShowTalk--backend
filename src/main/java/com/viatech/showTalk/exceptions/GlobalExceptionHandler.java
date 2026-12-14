package com.viatech.showTalk.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.MethodArgumentNotValidException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;

import static com.viatech.showTalk.exceptions.ApiErrorBody.buildBody;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(PollNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handlePollNotFound(
            PollNotFoundException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(CommentNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCommentNotFound(
            CommentNotFoundException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(OptionNotFoundInPollException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateUser(
            OptionNotFoundInPollException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(PollIsClosedException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateUser(
            PollIsClosedException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(UserAlreadyVotedInPollException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateUser(
            UserAlreadyVotedInPollException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(DuplicateUserException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateUser(
            DuplicateUserException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ProgramAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleProgramAlreadyExists(
            ProgramAlreadyExistsException exception, HttpServletRequest request){
        HttpStatus status = HttpStatus.CONFLICT;

        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(
            IllegalArgumentException exception,
            HttpServletRequest request) {

        HttpStatus status = HttpStatus.BAD_REQUEST;

        return ResponseEntity.status(status)
                .body(buildBody(
                        status, exception.getMessage(), request.getRequestURI()));
    }


    @ExceptionHandler(ProgramNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleProgramNotFound(
            ProgramNotFoundException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUserNotFoundException(
            UserNotFoundException exception,
            HttpServletRequest request) {

        HttpStatus status = HttpStatus.NOT_FOUND;

        return ResponseEntity.status(status)
                .body(buildBody(
                        status, exception.getMessage(), request.getRequestURI()));
    }


    @ExceptionHandler(ProgramIsNotLiveException.class)
    public ResponseEntity<Map<String, Object>> handleProgramIsNotLiveException(
            ProgramIsNotLiveException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        return ResponseEntity.status(status)
                .body(buildBody(status, exception.getMessage(), request.getRequestURI()));
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        Map<String, List<String>> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.computeIfAbsent(error.getField(), field -> new ArrayList<>())
                        .add(error.getDefaultMessage()));

        Map<String, Object> body = buildBody(
                HttpStatus.BAD_REQUEST, "Validation failed", request.getRequestURI());
        body.put("fieldErrors", fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthentication(
            AuthenticationException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status)
                .body(buildBody(status, "Invalid email or password", request.getRequestURI()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(
            AccessDeniedException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.FORBIDDEN;
        return ResponseEntity.status(status)
                .body(buildBody(status, "Access denied", request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpectedException(
            Exception exception,
            HttpServletRequest request
    ) {
        log.error("Unexpected error on {}", request.getRequestURI(), exception);

        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        return ResponseEntity.status(status)
                .body(buildBody(
                        status,
                        "An unexpected error occurred. Please try again later.",
                        request.getRequestURI()
                ));
    }
}
