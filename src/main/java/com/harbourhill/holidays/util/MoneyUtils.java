package com.harbourhill.holidays.util;

import com.harbourhill.holidays.model.DiscountCode;
import com.harbourhill.holidays.model.DiscountType;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtils {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private MoneyUtils() {
    }

    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentageOf(BigDecimal amount, int percent) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return round(amount.multiply(BigDecimal.valueOf(percent)).divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP));
    }

    public static BigDecimal fromPence(int pence) {
        return BigDecimal.valueOf(pence).divide(ONE_HUNDRED, 2, RoundingMode.UNNECESSARY);
    }

    public static int toPence(String amount) {
        return new BigDecimal(amount.trim()).multiply(ONE_HUNDRED).intValueExact();
    }

    public static int toPence(BigDecimal amount) {
        return amount.multiply(ONE_HUNDRED).setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    public static boolean isPositive(BigDecimal amount) {
        return amount != null && amount.signum() > 0;
    }

    public static BigDecimal discountFor(DiscountCode discountCode, BigDecimal price) {
        if (discountCode.getDiscountType() == DiscountType.PERCENTAGE) {
            return percentageOf(price, discountCode.getAmount().intValue());
        }
        return round(discountCode.getAmount().min(price));
    }
}
