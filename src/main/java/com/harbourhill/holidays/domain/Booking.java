package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentDeclineException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotFoundException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import static com.harbourhill.holidays.domain.AmendmentStatus.REQUESTED;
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

    @NonNull
    private final BookingReference reference;
    @NonNull
    private BookingStatus bookingStatus;
    @Getter
    private Amendment amendment;
    @Getter
    @NonNull
    private BookingDate bookingDate;

    /**
     * Attempts to create an amendment to the booking's current booking date.
     *
     * @param amendmentDate the provisional booking date for the amendment. Must be non-null and have the same number
     *                      of nights as the original booking date.
     * @return the newly created amendment
     */
    public Amendment amend(BookingDate amendmentDate) {
        validateAmendment(amendmentDate);

        log.info("Creating amendment for booking [{}]", reference.reference());
        Amendment amendment = new Amendment(REQUESTED, amendmentDate);
        this.amendment = amendment;
        return amendment;
    }

    /**
     * Confirms the open amendment associated with the booking. This will overwrite the existing booking's booking dates
     * with the amendment booking dates. Confirmation must only be performed on a booking with an open amendment.
     */
    public void confirmAmendment() {
        if (amendment == null) {
            log.error("Attempted to confirm amendment for booking [{}] but no amendment was present", reference.reference());
            throw new AmendmentNotFoundException("Amendment to confirm amendment found for booking " + "[" + reference.reference() + "] but none was found");
        }

        log.debug("Confirming amendment for booking [{}]", reference.reference());
        amendment.confirm();
        this.bookingDate = new BookingDate(amendment.getAmendmentDate().checkIn(), amendment.getAmendmentDate().checkOut());
        log.info("Amendment confirmed for booking [{}]. New booking dates: [{}] to [{}]", reference.reference(), bookingDate.checkIn(), bookingDate.checkOut());
    }

    /**
     * Declines the open amendment associated with the booking. This will leave the existing booking's booking dates unchanged.
     * Decline must only be performed on a booking with an open amendment.
     *
     * @param declineReason the reason for declining the amendment. Must be non-null.
     */
    public void declineAmendment(AmendmentDeclineReason declineReason) {
        if (amendment == null) {
            log.error("Attempted to decline amendment for booking [{}] but no amendment was present", reference.reference());
            throw new AmendmentNotFoundException("Attempted to decline amendment for booking " + "[" + reference.reference() + "] but none was found");
        }

        if (declineReason == null) {
            log.error("Attempted to decline amendment for booking [{}] but no decline reason was provided", reference.reference());
            throw new AmendmentDeclineException(AmendmentDeclineException.AmendmentDeclineRefusalReason.NO_DECLINE_REASON_PROVIDED);
        }

        log.debug("Declining amendment for booking [{}] for reason [{}]", reference.reference(), declineReason);
        amendment.decline();
        log.info("Amendment declined for booking [{}]. Reason: [{}]", reference.reference(), declineReason);

    }

    /**
     * Transitions the booking's amendment to an on request status while we await the final decision from the supplier.
     * The amendment status must be REQUESTED.
     */
    public void awaitAmendmentDecision() {
        if (amendment == null) {
            log.error("Attempted to move amendment to on request status for booking [{}] but no amendment was present", reference.reference());
            throw new AmendmentNotFoundException("Attempted to move amendment to on request status for booking " + "[" + reference.reference() + "] but none was found");
        }

        log.debug("Moving amendment to on request status for booking [{}]", reference.reference());
        amendment.onRequest();
        log.info("Amendment moved to on request status for booking [{}]", reference.reference());
    }

    /**
     * Get the booking's reference
     *
     * @return the booking's reference
     */
    public String getReference() {
        return reference.reference();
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
        if (!isConfirmed()) {
            log.error("Attempt to amend a booking [{}] that is not confirmed", reference.reference());
            throw new AmendmentNotAllowedException(BOOKING_NOT_CONFIRMED);
        }

        if (this.amendment != null && this.amendment.isOpen()) {
            log.error("Attempt to amend a booking [{}] that already has an open amendment", reference.reference());
            throw new AmendmentNotAllowedException(OPEN_AMENDMENT_ALREADY_EXISTS);
        }

        if (this.bookingDate.getNumberOfNights() != amendmentDate.getNumberOfNights()) {
            log.error("Attempt to amend a booking [{}] with a different number of nights than the original booking", reference.reference());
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
