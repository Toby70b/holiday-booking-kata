package com.harbourhill.holidays.util;

import java.time.LocalDate;

public final class CancellationRules {

    public static final int FREE_CANCELLATION_DAYS = 14;
    public static final int LATE_CANCELLATION_DAYS = 3;

    private CancellationRules() {
    }

    public static int refundPercentage(LocalDate checkInDate) {
        long daysBeforeArrival = DateUtils.daysUntil(checkInDate);
        if (daysBeforeArrival > FREE_CANCELLATION_DAYS) {
            return 100;
        }
        if (daysBeforeArrival >= LATE_CANCELLATION_DAYS) {
            return 50;
        }
        return 0;
    }

    public static LocalDate freeCancellationUntil(LocalDate checkInDate) {
        return checkInDate == null ? null : checkInDate.minusDays(FREE_CANCELLATION_DAYS);
    }
}
