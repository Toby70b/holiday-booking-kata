package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.util.BookingReferenceGenerator;

public record BookingReference(String reference) {

    public static BookingReference hotelReference() {
        String hotelReference = BookingReferenceGenerator.hotelReference();
        return new BookingReference(hotelReference);
    }
}
