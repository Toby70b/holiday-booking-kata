package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.domain.exceptions.IllegalStateTransitionException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class AmendmentTest {

    @Nested
    class StateTransitionTests {

        @ParameterizedTest
        @EnumSource(value = AmendmentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"REQUESTED", "ON_REQUEST"})
        void cannot_confirm_amendment_if_amendment_is_not_open(AmendmentStatus status) {
            Amendment amendment = new Amendment(status, null);
            IllegalStateTransitionException exception = assertThrows(IllegalStateTransitionException.class, amendment::confirm);
            assertEquals(String.format("Cannot confirm amendment with status: %s", status), exception.getMessage());
        }
    }

}