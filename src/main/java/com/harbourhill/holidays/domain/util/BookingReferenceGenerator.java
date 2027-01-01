package com.harbourhill.holidays.domain.util;

import java.security.SecureRandom;

public final class BookingReferenceGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    public static final String HOTEL_BOOKING_REFERENCE_PREFIX = "HH";
    public static final String CAR_HIRE_BOOKING_REFERENCE_PREFIX = "HHC";

    private BookingReferenceGenerator() {
    }

    public static String hotelReference() {
        return HOTEL_BOOKING_REFERENCE_PREFIX + randomChars(6);
    }

    public static String carHireReference() {
        return CAR_HIRE_BOOKING_REFERENCE_PREFIX + randomChars(6);
    }

    private static String randomChars(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
