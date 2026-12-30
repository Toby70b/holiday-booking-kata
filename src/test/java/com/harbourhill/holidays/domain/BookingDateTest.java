package com.harbourhill.holidays.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

class BookingDateTest {

    private final static LocalDate EXAMPLE_CHECK_IN = LocalDate.of(2026, 12, 20);
    private final static LocalDate EXAMPLE_CHECK_OUT = LocalDate.of(2026, 12, 24);

    @Test
    void check_in_date_cannot_be_null() {
        assertThatThrownBy(() -> new BookingDate(null, EXAMPLE_CHECK_OUT))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void check_out_date_cannot_be_null() {
        assertThatThrownBy(() -> new BookingDate(EXAMPLE_CHECK_IN, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void check_in_date_cannot_be_before_check_out_date() {
        LocalDate checkOut = EXAMPLE_CHECK_IN.minusDays(1);
        assertThatThrownBy(() -> new BookingDate(EXAMPLE_CHECK_IN, checkOut))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Check-in date must be before check-out date");
    }

    @Test
    void check_in_date_cannot_be_same_day_as_check_out_date() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        assertThatThrownBy(() -> new BookingDate(date, date))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Check-in date must be before check-out date");
    }

    @Test
    void calculates_number_of_nights_between_check_in_and_check_out_date() {
        BookingDate bookingDate = new BookingDate(EXAMPLE_CHECK_IN,EXAMPLE_CHECK_OUT);
        assertThat(bookingDate.getNumberOfNights()).isEqualTo(4L);
    }
}