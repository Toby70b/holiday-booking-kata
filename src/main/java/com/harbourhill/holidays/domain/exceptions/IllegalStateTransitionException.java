package com.harbourhill.holidays.domain.exceptions;

/**
 * Thrown when a business entity attempts to make a state transition which has violated business invariants.
 */
public class IllegalStateTransitionException extends RuntimeException {

    public IllegalStateTransitionException(String message) {
        super(message);
    }

    /**
     * Constructs an exception indicating that an invalid state transition has been attempted for a business entity.
     * The values provided are injected into the predefined exception message. All values must be provided.
     *
     * @param entityName      the name of the entity which attempted the invalid state transition e.g. Booking, Amendment etc.
     * @param entityReference the internal reference of the entity, useful for debugging and tracing the exception back
     *                        to the entity which caused it.
     * @param existingState   the existing state of the entity before the attempted state transition.
     * @param newState        the state the entity attempted to transition to which violated business invariants
     */
    public IllegalStateTransitionException(String entityName, String entityReference, String existingState, String newState) {
        super(String.format("Invalid state transition for %s [%s] from [%s] to [%s]", entityName, entityReference, existingState, newState));
    }
}
