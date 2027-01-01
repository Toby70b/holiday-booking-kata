package com.harbourhill.holidays.domain.exceptions;

/**
 * Exception thrown when a non-recoverable business error occurs as a result of an amendment not being found
 */
public class AmendmentNotFoundException extends RuntimeException {
    public AmendmentNotFoundException(String message) {
        super(message);
    }
}
