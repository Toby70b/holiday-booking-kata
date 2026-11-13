package com.harbourhill.holidays.model;

import java.util.List;

public final class BookingStatus {

    public static final String PENDING = "PENDING";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";
    public static final String FAILED = "FAILED";
    public static final String REJECTED = "REJECTED";

    public static final List<String> CANCELLABLE = List.of(PENDING, CONFIRMED, "BOOKED");

    private BookingStatus() {
    }
}
