package com.harbourhill.holidays.loyalty;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PointsCalculator {

    public static final int POINTS_PER_POUND = 1;
    public static final int POINTS_PER_POUND_REDEEMED = 100;

    private PointsCalculator() {
    }

    public static int pointsForSpend(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return 0;
        }
        return amount.setScale(0, RoundingMode.FLOOR).intValue() * POINTS_PER_POUND;
    }

    public static BigDecimal valueOfPoints(int points) {
        return BigDecimal.valueOf(points).divide(BigDecimal.valueOf(POINTS_PER_POUND_REDEEMED), 2, RoundingMode.DOWN);
    }
}
