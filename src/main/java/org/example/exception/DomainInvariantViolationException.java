package org.example.exception;

public class DomainInvariantViolationException extends RuntimeException {

    public DomainInvariantViolationException(String message) {
        super(message);
    }

    public DomainInvariantViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
