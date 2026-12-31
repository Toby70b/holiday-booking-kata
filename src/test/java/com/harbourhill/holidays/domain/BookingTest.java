package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException;
import com.harbourhill.holidays.domain.exceptions.AmendmentDeclineException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;

import static com.harbourhill.holidays.domain.AmendmentDeclineReason.SUPPLIER_DECLINED_AMENDMENT;
import static com.harbourhill.holidays.domain.AmendmentStatus.REQUESTED;
import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.AMENDMENT_NOT_OPEN;
import static com.harbourhill.holidays.domain.exceptions.AmendmentConfirmationException.AmendmentConfirmationRefusalReason.NO_AMENDMENT_FOUND;
import static com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException.AmendmentRefusalReason.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingTest {

    public static final BookingDate BOOKING_DATE = new BookingDate(LocalDate.now(), LocalDate.now().plusDays(1));
    public static final String HOTEL_BOOKING_REFERENCE_PREFIX = "HH";
    public static final int HOTEL_BOOKING_REFERENCE_EXPECTED_LENGTH = 8;

    @Nested
    class BookingCreation {
        @Test
        void new_bookings_are_created_with_valid_booking_reference() {
            //Given/When
            Booking booking = createConfirmedBookingWithNoAmendment();

            //Then
            assertThat(booking.getReference()).isNotEmpty();
            assertThat(booking.getReference()).startsWith(HOTEL_BOOKING_REFERENCE_PREFIX);
            assertThat(booking.getReference().length()).isEqualTo(HOTEL_BOOKING_REFERENCE_EXPECTED_LENGTH);
        }
    }

    @Nested
    class BookingAmendment {
        @ParameterizedTest
        @EnumSource(value = BookingStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"CONFIRMED"})
        void unconfirmed_booking_cannot_be_amended(BookingStatus bookingStatus) {
            //Given
            Booking booking = new Booking(BookingReference.hotelReference(), bookingStatus, null, BOOKING_DATE);

            //When/Then
            AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(BOOKING_DATE));
            assertThat(exception.getReason()).isEqualTo(BOOKING_NOT_CONFIRMED);
        }

        @Test
        void booking_can_only_have_one_open_amendment() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);

            //When/Then
            AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(BOOKING_DATE));
            assertThat(exception.getReason()).isEqualTo(OPEN_AMENDMENT_ALREADY_EXISTS);
        }

        @Test
        void booking_with_closed_amendment_can_be_amended() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);
            booking.confirmAmendment();

            BookingDate newBookingDate = new BookingDate(LocalDate.now().plusDays(1), LocalDate.now().plusDays(2));
            booking.amend(newBookingDate);

            //When/Then
            assertThat(booking.getAmendment()).isNotNull();
            assertThat(booking.getAmendment().getStatus()).isNotNull();
            assertThat(booking.getAmendment().getStatus()).isEqualTo(REQUESTED);
            assertThat(booking.getAmendment().getAmendmentDate().checkIn()).isEqualTo(newBookingDate.checkIn());
            assertThat(booking.getAmendment().getAmendmentDate().checkOut()).isEqualTo(newBookingDate.checkOut());
            assertThat(booking.getAmendment().getAmendmentDate().getNumberOfNights()).isEqualTo(1L);
        }

        @Test
        void amendment_must_be_for_same_number_of_nights_as_original_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate amendmentDate = new BookingDate(LocalDate.now(), LocalDate.now().plusDays(3));

            //When/Then
            AmendmentNotAllowedException exception = assertThrows(AmendmentNotAllowedException.class, () -> booking.amend(amendmentDate));
            assertThat(exception.getReason()).isEqualTo(AMENDMENT_TOTAL_NIGHTS_DIFFER_TO_ORIGINAL_BOOKING);
        }

        @Test
        void new_amendment_created_with_the_correct_status() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));

            //When
            booking.amend(amendmentDate);

            //Then
            assertThat(booking.getAmendment()).isNotNull();
            assertThat(booking.getAmendment().getStatus()).isNotNull();
            assertThat(booking.getAmendment().getStatus()).isEqualTo(REQUESTED);
        }

        @Test
        void new_amendment_created_with_the_correct_booking_dates() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));

            //When
            booking.amend(amendmentDate);

            //Then
            assertThat(booking.getAmendment()).isNotNull();
            assertThat(booking.getAmendment().getAmendmentDate()).isNotNull();
            assertThat(booking.getAmendment().getAmendmentDate().checkIn()).isEqualTo(amendmentDate.checkIn());
            assertThat(booking.getAmendment().getAmendmentDate().checkOut()).isEqualTo(amendmentDate.checkOut());
            assertThat(booking.getAmendment().getAmendmentDate().getNumberOfNights()).isEqualTo(1L);
        }

    }

    @Nested
    class AmendmentConfirmation {
        //TODO tests these with on_request and requested statuses
        @Test
        void confirm_amendment_updates_original_booking_date_with_amendment_booking_date() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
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
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
            booking.amend(amendmentDate);

            //When
            booking.confirmAmendment();

            //Then
            assertThat(booking.getAmendment().getStatus()).isEqualTo(AmendmentStatus.CONFIRMED);
        }

        @Test
        void cannot_confirm_amendment_when_booking_amendment_is_already_confirmed() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
            booking.amend(amendmentDate);
            booking.confirmAmendment();

            //When/Then
            AmendmentConfirmationException exception = assertThrows(AmendmentConfirmationException.class, booking::confirmAmendment);
            assertThat(exception.getReason()).isEqualTo(AMENDMENT_NOT_OPEN);
        }

        @Test
        void cannot_confirm_amendment_when_amendment_not_present_on_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();

            //When/Then
            AmendmentConfirmationException exception = assertThrows(AmendmentConfirmationException.class, booking::confirmAmendment);
            assertThat(exception.getReason()).isEqualTo(NO_AMENDMENT_FOUND);
        }

        @Test
        void cannot_confirm_amendment_when_amendment_has_been_declined() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //When/Then
            AmendmentConfirmationException exception = assertThrows(AmendmentConfirmationException.class, booking::confirmAmendment);
            assertThat(exception.getReason()).isEqualTo(AMENDMENT_NOT_OPEN);
        }
    }

    @Nested
    class AmendmentDecline {
        //TODO tests these with on_request and requested statuses
        @Test
        void decline_amendment_updates_amendment_status_to_declined() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);

            //When
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //Then
            assertThat(booking.getAmendment().getStatus()).isEqualTo(AmendmentStatus.DECLINED);
        }

        //TODO tests these with on_request and requested statuses
        @Test
        void decline_amendment_does_not_change_booking_dates() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate expectedBookingDate = new BookingDate(booking.getBookingDate().checkIn(), booking.getBookingDate().checkOut());
            booking.amend(new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6)));

            //When
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //Then
            assertThat(booking.getBookingDate().checkIn()).isEqualTo(expectedBookingDate.checkIn());
            assertThat(booking.getBookingDate().checkOut()).isEqualTo(expectedBookingDate.checkOut());
            assertThat(booking.getBookingDate().getNumberOfNights()).isEqualTo(expectedBookingDate.getNumberOfNights());
        }

        @Test
        void cannot_decline_amendment_when_amendment_already_declined() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //When/Then
            AmendmentDeclineException exception = assertThrows(AmendmentDeclineException.class,
                    () -> booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT));
            assertThat(exception.getReason()).isEqualTo(AmendmentDeclineException.AmendmentDeclineRefusalReason.AMENDMENT_NOT_OPEN);
        }

        @Test
        void cannot_decline_amendment_when_amendment_is_confirmed() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(BOOKING_DATE);
            booking.confirmAmendment();

            //When/Then
            AmendmentDeclineException exception = assertThrows(AmendmentDeclineException.class,
                    () -> booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT));
            assertThat(exception.getReason()).isEqualTo(AmendmentDeclineException.AmendmentDeclineRefusalReason.AMENDMENT_NOT_OPEN);
        }

        @Test
        void cannot_decline_amendment_when_amendment_not_present_on_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();

            //When/Then
            AmendmentDeclineException exception = assertThrows(AmendmentDeclineException.class,
                    () -> booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT));
            assertThat(exception.getReason()).isEqualTo(AmendmentDeclineException.AmendmentDeclineRefusalReason.NO_AMENDMENT_FOUND);
        }
    }

    private Booking createConfirmedBookingWithNoAmendment() {
        return new Booking(BookingReference.hotelReference(), BookingStatus.CONFIRMED, null, BOOKING_DATE);
    }

}