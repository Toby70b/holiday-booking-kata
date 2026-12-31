package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException;
import com.harbourhill.holidays.domain.exceptions.AmendmentDeclineException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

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
@AllArgsConstructor
public class Booking {

    private final BookingReference reference;
    private BookingStatus bookingStatus;
    @Getter
    private Amendment amendment;
    @Getter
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

        log.info("Creating amendment for booking [{}]", reference.getReference());
        Amendment amendment = new Amendment(REQUESTED, amendmentDate);
        this.amendment = amendment;
        return amendment;
    }

    public void confirmAmendment() {
        //TODO should validate that booking is open

        if (amendment == null) {
            log.error("Attempted to confirm amendment for booking [{}] but no amendment was present", reference.getReference());
            throw new AmendmentConfirmationException(NO_AMENDMENT_FOUND);
        }

        if (!amendment.isOpen()) {
            log.error("Attempted to confirm amendment for booking with [{}] but amendment is not open, amendment status = [{}]"
                    ,reference.getReference(), amendment.getStatus());
            throw new AmendmentConfirmationException(AMENDMENT_NOT_OPEN);
        }

        log.info("Confirming amendment for booking [{}]", reference.getReference());
        this.bookingDate = new BookingDate(amendment.getAmendmentDate().checkIn(), amendment.getAmendmentDate().checkOut());
        amendment.confirm();
    }

    public void declineAmendment(AmendmentDeclineReason declineReason) {
        if (amendment == null) {
            log.error("Attempted to decline amendment for booking [{}] but no amendment was present", reference.getReference());
            throw new AmendmentDeclineException(AmendmentDeclineException.AmendmentDeclineRefusalReason.NO_AMENDMENT_FOUND);
        }

        if (!amendment.isOpen()) {
            log.error("Attempted to decline amendment for booking [{}] but amendment is not open, amendment status = [{}]"
                    ,reference.getReference(), amendment.getStatus());
            throw new AmendmentDeclineException(AmendmentDeclineException.AmendmentDeclineRefusalReason.AMENDMENT_NOT_OPEN);
        }

        log.info("Declining amendment for booking [{}] for reason [{}]", reference.getReference(), declineReason);
        amendment.decline();
    }

    public void awaitAmendmentDecision() {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    /**
     * Get the booking's reference
     *
     * @return the booking's reference
     */
    public String getReference() {
        return reference.getReference();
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

    /**
     * Determine if the booking is confirmed
     *
     * @return true if the booking is confirmed, otherwise false
     */
    private boolean isConfirmed() {
        return bookingStatus == BookingStatus.CONFIRMED;
    }
}
