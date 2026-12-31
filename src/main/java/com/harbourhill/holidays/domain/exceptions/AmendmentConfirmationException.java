package com.harbourhill.holidays.domain.exceptions;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Exception thrown when a non-recoverable business error occurs when confirming an amendment.
 */
@RequiredArgsConstructor
@Getter
public class AmendmentConfirmationException extends RuntimeException {
    private final AmendmentConfirmationRefusalReason reason;

    /**
     * Enum indicating the reason the amendment could not be confirmed
     */
    public enum AmendmentConfirmationRefusalReason {
        /**
         * Attempt to confirm an amendment which does not exist.
         */
        NO_AMENDMENT_FOUND,

        /**
         * Attempt to confirm an amendment which is not in an open state.
         */
        AMENDMENT_NOT_OPEN
    }
}
