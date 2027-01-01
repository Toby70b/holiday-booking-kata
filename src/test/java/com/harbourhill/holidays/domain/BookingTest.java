package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.AmendmentDeclineException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotAllowedException;
import com.harbourhill.holidays.domain.exceptions.AmendmentNotFoundException;
import com.harbourhill.holidays.domain.exceptions.IllegalStateTransitionException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;

import static com.harbourhill.holidays.domain.AmendmentDeclineReason.SUPPLIER_DECLINED_AMENDMENT;
import static com.harbourhill.holidays.domain.AmendmentStatus.REQUESTED;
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

        @Test
        void booking_cannot_be_created_without_reference() {
            //When/Then
            NullPointerException exception = assertThrows(NullPointerException.class,
                    () -> new Booking(null, BookingStatus.CONFIRMED, null, BOOKING_DATE));
            assertThat(exception).hasMessageStartingWith("reference ");
        }

        @Test
        void booking_cannot_be_created_without_status() {
            //Given
            BookingReference reference = new BookingReference("HH123456");

            //When/Then
            NullPointerException exception = assertThrows(NullPointerException.class,
                    () -> new Booking(reference, null, null, BOOKING_DATE));
            assertThat(exception).hasMessageStartingWith("bookingStatus ");
        }

        @Test
        void booking_cannot_be_created_without_booking_date() {
            //Given
            BookingReference reference = new BookingReference("HH123456");

            //When/Then
            NullPointerException exception = assertThrows(NullPointerException.class,
                    () -> new Booking(reference, BookingStatus.CONFIRMED, null, null));
            assertThat(exception).hasMessageStartingWith("bookingDate ");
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
        void cannot_confirm_amendment_when_amendment_not_present_on_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate expectedBookingDate = new BookingDate(booking.getBookingDate().checkIn(), booking.getBookingDate().checkOut());

            //When/Then
            assertThrows(AmendmentNotFoundException.class, booking::confirmAmendment);
            verifyBookingDatesUnchanged(expectedBookingDate, booking);
        }

        @Test
        void failure_to_confirm_amendment_does_not_alter_booking_dates() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate expectedBookingDate = new BookingDate(booking.getBookingDate().checkIn(), booking.getBookingDate().checkOut());
            BookingDate amendmentDate = new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6));
            booking.amend(amendmentDate);
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //When/Then
            assertThrows(IllegalStateTransitionException.class, booking::confirmAmendment);
            verifyBookingDatesUnchanged(expectedBookingDate, booking);
        }
    }

    @Nested
    class AmendmentDecline {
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

        @Test
        void decline_amendment_does_not_change_booking_dates() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate expectedBookingDate = new BookingDate(booking.getBookingDate().checkIn(), booking.getBookingDate().checkOut());
            booking.amend(new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6)));

            //When
            booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT);

            //Then
            verifyBookingDatesUnchanged(expectedBookingDate, booking);
        }

        @Test
        void cannot_decline_amendment_when_amendment_not_present_on_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();

            //When/Then
            assertThrows(AmendmentNotFoundException.class,
                    () -> booking.declineAmendment(SUPPLIER_DECLINED_AMENDMENT));
        }

        @Test
        void cannot_decline_amendment_without_reason() {
            // Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6)));

            //When/Then
            AmendmentDeclineException exception = assertThrows(AmendmentDeclineException.class,
                    () -> booking.declineAmendment(null));
            assertThat(exception.getReason()).isEqualTo(AmendmentDeclineException.AmendmentDeclineRefusalReason.NO_DECLINE_REASON_PROVIDED);
        }
    }

    @Nested
    class AmendmentOnRequest {

        @Test
        void amendment_on_request_updates_amendment_status() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            booking.amend(new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6)));

            //When
            booking.awaitAmendmentDecision();

            //Then
            assertThat(booking.getAmendment().getStatus()).isEqualTo(AmendmentStatus.ON_REQUEST);
        }

        @Test
        void amendment_on_request_does_not_change_booking_dates() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();
            BookingDate expectedBookingDate = new BookingDate(booking.getBookingDate().checkIn(), booking.getBookingDate().checkOut());
            booking.amend(new BookingDate(LocalDate.now().plusDays(5), LocalDate.now().plusDays(6)));

            //When
            booking.awaitAmendmentDecision();

            //Then
            verifyBookingDatesUnchanged(expectedBookingDate, booking);
        }

        @Test
        void cannot_place_amendment_on_request_if_no_amendment_found_on_booking() {
            //Given
            Booking booking = createConfirmedBookingWithNoAmendment();

            //When/Then
            assertThrows(AmendmentNotFoundException.class, booking::awaitAmendmentDecision);
        }
    }

    private Booking createConfirmedBookingWithNoAmendment() {
        return new Booking(BookingReference.hotelReference(), BookingStatus.CONFIRMED, null, BOOKING_DATE);
    }

    private void verifyBookingDatesUnchanged(BookingDate expectedBookingDate, Booking actualBooking) {
        assertThat(expectedBookingDate.checkIn()).isEqualTo(actualBooking.getBookingDate().checkIn());
        assertThat(expectedBookingDate.checkOut()).isEqualTo(actualBooking.getBookingDate().checkOut());
        assertThat(expectedBookingDate.getNumberOfNights()).isEqualTo(actualBooking.getBookingDate().getNumberOfNights());
    }
}