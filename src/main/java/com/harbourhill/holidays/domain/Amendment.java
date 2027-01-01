package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.IllegalStateTransitionException;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Amendment {

    private AmendmentStatus status;
    private final BookingDate amendmentDate;

    void confirm() {
        if (!isOpen()) {
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot confirm amendment with status: " + status);
        }
        this.status = AmendmentStatus.CONFIRMED;
    }

    void decline() {
        if (!isOpen()) {
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot decline amendment with status: " + status);
        }
        this.status = AmendmentStatus.DECLINED;
    }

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

    public boolean isOpen() {
        return status == AmendmentStatus.REQUESTED || status == AmendmentStatus.ON_REQUEST;
    }
}
