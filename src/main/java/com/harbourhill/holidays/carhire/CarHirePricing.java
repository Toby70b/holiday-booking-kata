package com.harbourhill.holidays.carhire;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class CarHirePricing {

    public static final int YOUNG_DRIVER_AGE = 25;
    public static final int MINIMUM_DRIVER_AGE = 21;
    public static final int YOUNG_DRIVER_SURCHARGE_PENCE_PER_DAY = 1500;

    private CarHirePricing() {
    }

    public static int rentalDays(LocalDate pickupDate, LocalDate dropoffDate) {
        long days = ChronoUnit.DAYS.between(pickupDate, dropoffDate);
        return (int) Math.max(1, days);
    }

    public static boolean isYoungDriver(int driverAge) {
        return driverAge < YOUNG_DRIVER_AGE;
    }

    public static int totalPence(int dailyRatePence, int days, int driverAge) {
        int total = dailyRatePence * days;
        if (isYoungDriver(driverAge)) {
            total += YOUNG_DRIVER_SURCHARGE_PENCE_PER_DAY * days;
        }
        return total;
    }
}
