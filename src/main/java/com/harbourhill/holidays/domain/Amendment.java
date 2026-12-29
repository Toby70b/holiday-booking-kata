package com.harbourhill.holidays.domain;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public class Amendment {
    AmendmentStatus status;

    public boolean isOpen(){
        return status == AmendmentStatus.REQUESTED || status == AmendmentStatus.ON_REQUEST;
    }
}
