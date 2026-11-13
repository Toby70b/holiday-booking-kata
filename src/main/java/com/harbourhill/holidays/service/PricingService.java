package com.harbourhill.holidays.service;

import com.harbourhill.holidays.config.BookingProperties;
import com.harbourhill.holidays.loyalty.InsufficientPointsException;
import com.harbourhill.holidays.loyalty.LoyaltyService;
import com.harbourhill.holidays.loyalty.PointsCalculator;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.util.DateUtils;
import com.harbourhill.holidays.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PricingService {

    private final DiscountCodeService discountCodeService;
    private final LoyaltyService loyaltyService;
    private final BookingProperties bookingProperties;

    public BigDecimal hotelPrice(Hotel hotel, LocalDate checkIn, LocalDate checkOut) {
        long nights = DateUtils.nightsBetween(checkIn, checkOut);
        return MoneyUtils.round(hotel.getNightlyRate().multiply(BigDecimal.valueOf(nights)));
    }

    public void priceHotelBooking(Booking booking, Hotel hotel, String discountCode, Integer pointsToRedeem) {
        BigDecimal total = hotelPrice(hotel, booking.getCheckInDate(), booking.getCheckOutDate());
        booking.setTotalPrice(total);

        BigDecimal discount = BigDecimal.ZERO;
        if (discountCode != null && !discountCode.isBlank()) {
            discount = discountCodeService.calculateDiscount(discountCode, booking.getCustomer().getId(), total);
            booking.setDiscountCode(discountCode.trim().toUpperCase());
        }
        booking.setDiscountAmount(discount);

        BigDecimal afterDiscount = total.subtract(discount);
        BigDecimal pointsValue = BigDecimal.ZERO;
        int points = pointsToRedeem == null ? 0 : pointsToRedeem;
        if (points > 0) {
            String email = booking.getCustomer().getEmail();
            int balance = loyaltyService.balanceFor(email);
            if (balance < points) {
                throw new InsufficientPointsException(email, points, balance);
            }
            pointsValue = PointsCalculator.valueOfPoints(points);
            BigDecimal maxPointsValue = MoneyUtils.percentageOf(afterDiscount,
                    bookingProperties.getLoyalty().getMaxRedemptionPercent());
            if (pointsValue.compareTo(maxPointsValue) > 0) {
                throw new BookingValidationException("Points can cover at most "
                        + bookingProperties.getLoyalty().getMaxRedemptionPercent() + "% of the booking");
            }
        }
        booking.setPointsRedeemed(points);
        booking.setAmountPaid(MoneyUtils.round(afterDiscount.subtract(pointsValue)));
    }
}
