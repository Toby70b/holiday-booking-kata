package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.BOOKING_NOT_CONFIRMED;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.OPEN_AMENDMENT_ALREADY_EXISTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingTest {

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"CONFIRMED"})
    void unconfirmed_booking_cannot_be_amended(BookingStatus bookingStatus) {
        //Given
        Booking booking = new Booking(bookingStatus);

        //When/Then
        AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, booking::amend);
        assertThat(exception.getReason()).isEqualTo(BOOKING_NOT_CONFIRMED);
    }

    @Test
    void booking_can_only_have_one_open_amendment() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED);
        booking.amend();

        //When/Then
        AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, booking::amend);
        assertThat(exception.getReason()).isEqualTo(OPEN_AMENDMENT_ALREADY_EXISTS);
    }

}