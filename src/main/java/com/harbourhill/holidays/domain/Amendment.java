package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.IllegalStateTransitionException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;

/**
 * Entity that represents an amendment to a booking
 */
@AllArgsConstructor
@Getter
public class Amendment {

    @NonNull
    private AmendmentStatus status;

    @NonNull
    private final BookingDate amendmentDate;

    /**
     * Confirm the amendment, this updates the status. The amendment must be open for confirmation to succeed.
     */
    void confirm() {
        if (!isOpen()) {
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot confirm amendment with status: " + status);
        }
        this.status = AmendmentStatus.CONFIRMED;
    }

    /**
     * Decline the amendment, this updates the status. The amendment must be open for confirmation to succeed.
     */
    void decline() {
        if (!isOpen()) {
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot decline amendment with status: " + status);
        }
        this.status = AmendmentStatus.DECLINED;
    }

    /**
     * Mark the amendment as on request, this updates the status. This can only be done if the amendment is in a requested status.
     */
    void onRequest() {
        if (!this.isRequested()) {
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot move amendment to on request status, as its status is: " + status);
        }
        this.status = AmendmentStatus.ON_REQUEST;
    }

    public boolean isRequested() {
        return this.status == AmendmentStatus.REQUESTED;
    }

    /**
     * Determines whether the amendment is open, meaning it can be confirmed or declined
     *
     * @return true if the amendment is open, otherwise false
     */
    public boolean isOpen() {
        return status == AmendmentStatus.REQUESTED || status == AmendmentStatus.ON_REQUEST;
    }
}
