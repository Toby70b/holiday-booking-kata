package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import static com.harbourhill.holidays.domain.AmendmentStatus.ON_REQUEST;
import static com.harbourhill.holidays.domain.AmendmentStatus.REQUESTED;
import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.AMENDMENT_NOT_OPEN;
import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.NO_AMENDMENT_FOUND;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.*;

/**
 * Aggregate root for a booking. Identified by a unique booking reference. Represents An agreement between HH and the
 * customer, purchased by the customer, for a hotel room for a limited time.
 * <p></p>
 * The Aggregate maintains the following invariants:
 * <ul>
 *     <li>The booking dates cannot be null</li>
 *     <li>There can only be up to one open amendment associated with a booking</li>
 *     <li>The booking must be confirmed before any amendment can be associated with it</li>
 * </ul>
 *
 */
@Slf4j
@Getter
public class Booking {

    public Booking(BookingStatus bookingStatus, BookingDate bookingDate) {
        this.bookingStatus = bookingStatus;
        this.bookingDate = bookingDate;
    }

    private BookingStatus bookingStatus;
    private Amendment amendment;
    private BookingDate bookingDate;

    /**
     * Attempts to create an amendment to the booking's current booking date.
     *
     * @param amendmentDate the provisional booking date for the amendment. Must be non-null and have the same number
     *                      of nights as the original booking date.
     * @return the newly created amendment
     * @throws AmendmentNotAllowedException if amendment is not allowed due to business rules
     */
    public Amendment amend(BookingDate amendmentDate) {
        validateAmendment(amendmentDate);

        log.info("Creating amendment for booking with status {} and booking date {}", bookingStatus, bookingDate);
        Amendment amendment = new Amendment(REQUESTED, amendmentDate);
        this.amendment = amendment;
        return amendment;
    }

    public void confirmAmendment() {
        //TODO should validate that booking is open

        if (amendment == null) {
            log.error("Attempted to confirm amendment for booking with status {} and booking date {} but no amendment exists", bookingStatus, bookingDate);
            throw new AmendmentConfirmationException(NO_AMENDMENT_FOUND);
        }

        if (!amendment.isOpen()) {
            log.error("Attempted to confirm amendment for booking with status {} and booking date {} but amendment is not open", bookingStatus, bookingDate);
            throw new AmendmentConfirmationException(AMENDMENT_NOT_OPEN);
        }

        log.info("Confirming amendment for booking with status {} and booking date {}", bookingStatus, bookingDate);
        this.bookingDate = new BookingDate(amendment.getAmendmentDate().checkIn(), amendment.getAmendmentDate().checkOut());
        amendment.confirm();
    }

    public void declineAmendment() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    public void awaitAmendmentDecision() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    /**
     * Validate that an amendment is valid using both the booking state and the amendment. The following assertions are validated:
     * <ul>
     *     <li>The booking must be confirmed</li>
     *     <li>The booking must not already have an open amendment</li>
     *     <li>The amendment must be for the same number of nights as the original booking. This is a restriction
     *         specifically for the MVP</li>
     * </ul>
     *
     * @param amendmentDate the amendment date to validate against the booking
     * @throws AmendmentNotAllowedException if any of the above assertions are violated
     */
    private void validateAmendment(BookingDate amendmentDate) {
        //TODO we should also check the booking is not in the past.

        if (!isConfirmed()) {
            log.error("Attempt to amend a booking that is not confirmed");
            throw new AmendmentNotAllowedException(BOOKING_NOT_CONFIRMED);
        }

        if (this.amendment != null && this.amendment.isOpen()) {
            log.error("Attempt to amend a booking that already has an open amendment");
            throw new AmendmentNotAllowedException(OPEN_AMENDMENT_ALREADY_EXISTS);
        }

        if (this.bookingDate.getNumberOfNights() != amendmentDate.getNumberOfNights()) {
            log.error("Attempt to amend a booking with a different number of nights than the original booking");
            throw new AmendmentNotAllowedException(AMENDMENT_TOTAL_NIGHTS_DIFFER_TO_ORIGINAL_BOOKING);
        }
    }

    private boolean isConfirmed() {
        return bookingStatus == BookingStatus.CONFIRMED;
    }
}
