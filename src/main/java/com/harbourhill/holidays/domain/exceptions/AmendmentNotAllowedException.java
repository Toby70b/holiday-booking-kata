package com.harbourhill.holidays.domain.exceptions;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Exception thrown when a non-recoverable business error occurs when amending a booking.
 */
@RequiredArgsConstructor
@Getter
public class AmendmentNotAllowedException extends RuntimeException {
    private final AmendmentRefusalReason reason;

    /**
     * Enum indicating the reason the amendment was refused
     */
    public enum AmendmentRefusalReason {
        /**
         * Amendment attempt on a non-confirmed booking.
         */
        BOOKING_NOT_CONFIRMED,

        /**
         * Amendment attempt on a booking that already has an open amendment.
         */
        OPEN_AMENDMENT_ALREADY_EXISTS
    }
}
