package com.harbourhill.holidays.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "holidays")
public class BookingProperties {

    private Cancellation cancellation = new Cancellation();
    private Loyalty loyalty = new Loyalty();
    private Booking booking = new Booking();

    @Data
    public static class Cancellation {
        private int fullRefundDays = 14;
        private int partialRefundDays = 3;
        private int partialRefundPercent = 50;
    }

    @Data
    public static class Loyalty {
        private int maxRedemptionPercent = 50;
    }

    @Data
    public static class Booking {
        private int maxNights = 28;
    }
}
