package com.harbourhill.holidays.domain.exceptions;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Exception thrown when a non-recoverable business error occurs when declining an amendment.
 */
@RequiredArgsConstructor
@Getter
public class AmendmentDeclineException extends RuntimeException {
    private final AmendmentDeclineRefusalReason reason;

    /**
     * Enum indicating the reason the amendment could not be declined
     */
    public enum AmendmentDeclineRefusalReason {
        /**
         * Attempt to decline an amendment without providing a reason
         */
        NO_DECLINE_REASON_PROVIDED
    }
}
