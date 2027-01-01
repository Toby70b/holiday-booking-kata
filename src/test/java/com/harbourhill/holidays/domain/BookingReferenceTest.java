package com.harbourhill.holidays.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingReferenceTest {

    @Test
    void booking_reference_is_created_with_provided_reference() {
        // Given
        String reference = "ABC123";

        // When
        BookingReference bookingReference = new BookingReference(reference);

        // Then
        assertEquals(reference, bookingReference.reference());
    }

    @Test
    void booking_reference_cannot_be_created_without_reference() {
        // When/Then
        assertThrows(NullPointerException.class, () -> new BookingReference(null));
    }

}