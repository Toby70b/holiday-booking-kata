package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import lombok.extern.slf4j.Slf4j;

import static com.harbourhill.holidays.domain.AmendmentStatus.ON_REQUEST;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.BOOKING_NOT_CONFIRMED;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.OPEN_AMENDMENT_ALREADY_EXISTS;

@Slf4j
public class Booking {

    public Booking(BookingStatus bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    private BookingStatus bookingStatus;
    private Amendment amendment;

    public Amendment amend(){
        if (!isConfirmed()){
            log.error("Attempt to amend a booking that is not confirmed");
            throw new AmendmentNotAllowedException(BOOKING_NOT_CONFIRMED);
        }

        if(amendment != null && amendment.isOpen()){
            log.error("Attempt to amend a booking that already has an open amendment");
            throw new AmendmentNotAllowedException(OPEN_AMENDMENT_ALREADY_EXISTS);
        }

        Amendment amendment = new Amendment(ON_REQUEST);
        this.amendment = amendment;
        return amendment;
    }


    private boolean isConfirmed() {
        return bookingStatus == BookingStatus.CONFIRMED;
    }
}
