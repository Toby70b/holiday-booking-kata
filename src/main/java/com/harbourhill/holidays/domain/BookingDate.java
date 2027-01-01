package com.harbourhill.holidays.domain;

import lombok.NonNull;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Value object representing the check-in and check-out dates for a booking.
 */
public record BookingDate(LocalDate checkIn, LocalDate checkOut) {

    /**
     * Creates a new value object. the following invariants are validated:
     * <ul>
     *     <li>The check-in date must be before the check-out date</li>
     * </ul>
     *
     * @param checkIn  the check-in date for the booking. Must be non-null
     * @param checkOut the check-out date for the booking. Must be non-null
     * @throws IllegalArgumentException if any of the above invariants are violated
     */
    public BookingDate(@NonNull LocalDate checkIn, @NonNull LocalDate checkOut) {
        if (ChronoUnit.DAYS.between(checkIn, checkOut) <= 0) {
            throw new IllegalArgumentException("Check-in date must be before check-out date");
        }

        this.checkIn = checkIn;
        this.checkOut = checkOut;
    }

    /**
     * Used to calculate the number of nights between the check-in and check-out dates.
     *
     * @return a number representing the number of nights between the check-in and check-out dates.
     */
    public long getNumberOfNights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }
}
