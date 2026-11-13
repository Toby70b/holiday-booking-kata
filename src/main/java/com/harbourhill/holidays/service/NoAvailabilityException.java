package com.harbourhill.holidays.service;

public class NoAvailabilityException extends SupplierException {

    private final String bookingReference;

    public NoAvailabilityException(String supplierCode, String bookingReference, String message) {
        super(supplierCode, message);
        this.bookingReference = bookingReference;
    }

    public String getBookingReference() {
        return bookingReference;
    }
}
