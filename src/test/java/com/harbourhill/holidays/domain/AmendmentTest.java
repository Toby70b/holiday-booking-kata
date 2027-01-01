package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.IllegalStateTransitionException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;

import static com.harbourhill.holidays.domain.AmendmentStatus.*;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class AmendmentTest {

    public static final BookingDate BOOKING_DATE = new BookingDate(LocalDate.now(), LocalDate.now().plusDays(1));

    @Nested
    class AmendmentCreation {

        @ParameterizedTest
        @EnumSource(AmendmentStatus.class)
        void amendment_is_created_with_provided_status(AmendmentStatus status){
            // When
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            // Then
            assertThat(amendment.getStatus()).isEqualTo(status);
        }

        @Test
        void amendment_is_created_with_provided_booking_dates(){
            // When
            Amendment amendment = new Amendment(REQUESTED, BOOKING_DATE);

            // Then
            assertThat(amendment.getAmendmentDate()).isEqualTo(BOOKING_DATE);
        }

        @Test
        void amendment_cannot_be_created_without_status(){
            // When/Then
            assertThrows(NullPointerException.class, () -> new Amendment(null, BOOKING_DATE));
        }

        @Test
        void amendment_cannot_be_created_without_booking_date(){
            // When/Then
            assertThrows(NullPointerException.class, () -> new Amendment(REQUESTED, null));
        }
    }

    @Nested
    class AmendmentOnRequest {

        @Test
        void on_request_changes_status_to_on_request() {
            //Given
            Amendment amendment = new Amendment(REQUESTED, BOOKING_DATE);

            // When
            amendment.onRequest();

            //Then
            assertThat(amendment.getStatus()).isEqualTo(AmendmentStatus.ON_REQUEST);
        }

        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"REQUESTED"})
        void cannot_move_amendment_to_on_request_if_amendment_is_not_in_requested_status(AmendmentStatus status) {
            //Given
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            //When/Then
            IllegalStateTransitionException exception = assertThrows(IllegalStateTransitionException.class, amendment::onRequest);
            assertEquals(String.format("Cannot move amendment to on request status, as its status is: %s", status), exception.getMessage());
            assertThat(amendment.getStatus()).isEqualTo(status);
        }
    }

    @Nested
    class AmendmentConfirmation {
        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"DECLINED", "CONFIRMED"})
        void confirming_open_amendment_changes_status(AmendmentStatus status) {
            //Given
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            // When
            amendment.confirm();

            //Then
            assertThat(amendment.getStatus()).isEqualTo(CONFIRMED);
        }

        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"REQUESTED", "ON_REQUEST"})
        void cannot_confirm_amendment_if_amendment_is_not_open(AmendmentStatus status) {
            //Given
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            //When/Then
            IllegalStateTransitionException exception = assertThrows(IllegalStateTransitionException.class, amendment::confirm);
            assertEquals(String.format("Cannot confirm amendment with status: %s", status), exception.getMessage());
            assertThat(amendment.getStatus()).isEqualTo(status);
        }
    }

    @Nested
    class AmendmentDecline {
        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"DECLINED", "CONFIRMED"})
        void declining_open_amendment_changes_status(AmendmentStatus status) {
            //Given
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            // When
            amendment.decline();

            //Then
            assertThat(amendment.getStatus()).isEqualTo(DECLINED);
        }

        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"REQUESTED", "ON_REQUEST"})
        void cannot_decline_amendment_if_amendment_is_not_open(AmendmentStatus status) {
            //Given
            Amendment amendment = new Amendment(status, BOOKING_DATE);

            //When/Then
            IllegalStateTransitionException exception = assertThrows(IllegalStateTransitionException.class, amendment::decline);
            assertEquals(String.format("Cannot decline amendment with status: %s", status), exception.getMessage());
            assertThat(amendment.getStatus()).isEqualTo(status);
        }
    }
}