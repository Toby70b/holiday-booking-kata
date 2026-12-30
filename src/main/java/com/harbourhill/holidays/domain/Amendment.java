package com.harbourhill.holidays.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Amendment {
    private AmendmentStatus status;
    private final BookingDate amendmentDate;

    public void confirm() {
        this.status = AmendmentStatus.CONFIRMED;
    }

    public boolean isOpen(){
        return status == AmendmentStatus.REQUESTED || status == AmendmentStatus.ON_REQUEST;
    }
}
