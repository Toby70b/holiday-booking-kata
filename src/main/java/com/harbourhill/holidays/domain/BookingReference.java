package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.util.BookingReferenceGenerator;
import lombok.NonNull;

/**
 * Value object representing the reference for a booking. This is used between HH and the customer to uniquely identify
 * a given booking.
 *
 * @param reference the reference for the booking. Must be non-null
 */
public record BookingReference(@NonNull String reference) {

    /**
     * Factory method to create a hotel booking reference following HH's standards. Must be used whenever creating a
     * new hotel booking.
     *
     * @return a string representing a unique reference for a hotel booking.
     */
    public static BookingReference hotelReference() {
        String hotelReference = BookingReferenceGenerator.hotelReference();
        return new BookingReference(hotelReference);
    }
}
