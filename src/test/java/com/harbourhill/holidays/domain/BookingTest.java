package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;

import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.AMENDMENT_NOT_OPEN;
import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.NO_AMENDMENT_FOUND;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingTest {

    public static final BookingDate BOOKING_DATE = new BookingDate(LocalDate.now(), LocalDate.now().plusDays(1));

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"CONFIRMED"})
    void unconfirmed_booking_cannot_be_amended(BookingStatus bookingStatus) {
        //Given
        Booking booking = new Booking(bookingStatus, BOOKING_DATE);

        //When/Then
        AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(BOOKING_DATE));
        assertThat(exception.getReason()).isEqualTo(BOOKING_NOT_CONFIRMED);
    }

    @Test
    void booking_can_only_have_one_open_amendment() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);
        booking.amend(BOOKING_DATE);

        //When/Then
        AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(BOOKING_DATE));
        assertThat(exception.getReason()).isEqualTo(OPEN_AMENDMENT_ALREADY_EXISTS);
    }

    @Test
    void amendment_must_be_for_same_number_of_nights_as_original_booking() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);
        BookingDate amendmentDate = new BookingDate(LocalDate.now(), LocalDate.now().plusDays(3));

        //When/Then
        AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(amendmentDate));
        assertThat(exception.getReason()).isEqualTo(AMENDMENT_TOTAL_NIGHTS_DIFFER_TO_ORIGINAL_BOOKING);
    }

    //TODO tests these with on_request and requested statuses
    @Test
    void confirm_amendment_updates_original_booking_date_with_amendment_booking_date() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);
        BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
        booking.amend(amendmentDate);

        //When
        booking.confirmAmendment();

        //Then
        assertThat(booking.getBookingDate().checkIn()).isEqualTo(amendmentDate.checkIn());
        assertThat(booking.getBookingDate().checkOut()).isEqualTo(amendmentDate.checkOut());
        assertThat(booking.getBookingDate().getNumberOfNights()).isEqualTo(amendmentDate.getNumberOfNights());
    }

    //TODO tests these with on_request and requested statuses
    @Test
    void confirm_amendment_updates_amendment_status_to_confirmed() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);
        BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
        booking.amend(amendmentDate);

        //When
        booking.confirmAmendment();

        //Then
        assertThat(booking.getAmendment().getStatus()).isEqualTo(AmendmentStatus.CONFIRMED);
    }

    //TODO test this with other closed status (declined)
    @Test
    void cannot_confirm_amendment_when_booking_amendment_is_not_open() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);
        BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
        booking.amend(amendmentDate);
        booking.confirmAmendment();

        //When/Then
        AmendmentConfirmationException exception = assertThrows(AmendmentConfirmationException.class, booking::confirmAmendment);
        assertThat(exception.getReason()).isEqualTo(AMENDMENT_NOT_OPEN);
    }

    @Test
    void cannot_confirm_amendment_when_booking_amendment_is_null() {
        //Given
        Booking booking = new Booking(BookingStatus.CONFIRMED, BOOKING_DATE);

        //When/Then
        AmendmentConfirmationException exception = assertThrows(AmendmentConfirmationException.class, booking::confirmAmendment);
        assertThat(exception.getReason()).isEqualTo(NO_AMENDMENT_FOUND);
    }

    //TODO tests these when booking is not open

}