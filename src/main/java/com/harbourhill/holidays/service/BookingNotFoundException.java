package com.harbourhill.holidays.service;

public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(String reference) {
        super("Booking " + reference + " not found");
    }
}
