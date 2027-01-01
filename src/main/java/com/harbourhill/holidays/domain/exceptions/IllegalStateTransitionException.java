package com.harbourhill.holidays.domain.exceptions;

/**
 * Thrown when a business entity attempts to make a state transition which has violated business invariants.
 */
public class IllegalStateTransitionException extends RuntimeException {

    public IllegalStateTransitionException(String message) {
        super(message);
    }

}
