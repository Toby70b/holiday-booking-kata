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
        if(!isOpen()){
            // TODO add error log once we add amendment reference here
            throw new IllegalStateTransitionException("Cannot confirm amendment with status: " + status);
        }
        this.status = AmendmentStatus.CONFIRMED;
    }

    void decline() {
        this.status = AmendmentStatus.DECLINED;
    }

    void onRequest() {
        this.status = AmendmentStatus.ON_REQUEST;
    }

    public boolean isOpen(){
        return status == AmendmentStatus.REQUESTED || status == AmendmentStatus.ON_REQUEST;
    }
}
