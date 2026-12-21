package org.example.exception;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.example.constants.BookingConstants;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        Map<String, String> invalidFields = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            String message = fieldError.getDefaultMessage() != null
                    ? fieldError.getDefaultMessage()
                    : "Invalid value";
            invalidFields.merge(fieldError.getField(), message, (first, second) -> first + "; " + second);
        }
        ProblemDetail problem = buildProblem(
                HttpStatus.BAD_REQUEST,
                BookingConstants.PROBLEM_TYPE_VALIDATION_ERROR,
                "Validation Failed",
                "One or more request fields are invalid",
                request);
        problem.setProperty("invalidFields", invalidFields);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMalformedJson(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                BookingConstants.PROBLEM_TYPE_MALFORMED_REQUEST,
                "Malformed JSON Request",
                "Request body is malformed or contains invalid values",
                request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                BookingConstants.PROBLEM_TYPE_INVALID_PARAMETER,
                "Invalid Parameter",
                "Invalid value for parameter: " + exception.getName(),
                request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.NOT_FOUND,
                BookingConstants.PROBLEM_TYPE_RESOURCE_NOT_FOUND,
                "Resource Not Found",
                exception.getMessage(),
                request);
    }

    @ExceptionHandler(DomainInvariantViolationException.class)
    public ProblemDetail handleBusinessConflict(
            DomainInvariantViolationException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.CONFLICT,
                BookingConstants.PROBLEM_TYPE_BUSINESS_RULE_VIOLATION,
                "Business Rule Violation",
                exception.getMessage(),
                request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.CONFLICT,
                BookingConstants.PROBLEM_TYPE_DATA_INTEGRITY_CONFLICT,
                "Data Integrity Conflict",
                "Request conflicts with existing persisted data",
                request);
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ProblemDetail handleOptimisticLockConflict(
            RuntimeException exception,
            HttpServletRequest request) {
        return buildProblem(
                HttpStatus.CONFLICT,
                BookingConstants.PROBLEM_TYPE_OPTIMISTIC_LOCK_CONFLICT,
                "Concurrent Modification Conflict",
                "The resource was modified by another request. Please retry.",
                request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(
            Exception exception,
            HttpServletRequest request) {
        log.error("Unhandled exception for request {}", request.getRequestURI(), exception);
        return buildProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                BookingConstants.PROBLEM_TYPE_INTERNAL_ERROR,
                "Internal Server Error",
                "An unexpected error occurred",
                request);
    }

    private ProblemDetail buildProblem(
            HttpStatus status,
            String typeUri,
            String title,
            String detail,
            HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(typeUri));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
