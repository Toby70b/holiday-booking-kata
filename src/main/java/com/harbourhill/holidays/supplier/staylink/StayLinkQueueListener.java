package com.harbourhill.holidays.supplier.staylink;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harbourhill.holidays.loyalty.LoyaltyService;
import com.harbourhill.holidays.loyalty.PointsCalculator;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.BookingStatus;
import com.harbourhill.holidays.model.Refund;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.repository.RefundRepository;
import com.harbourhill.holidays.util.CancellationRules;
import com.harbourhill.holidays.util.MoneyUtils;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
public class StayLinkQueueListener {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private LoyaltyService loyaltyService;

    @Autowired
    private ObjectMapper objectMapper;

    @SqsListener("${suppliers.staylink.queue-name}")
    @Transactional
    public void onMessage(String payload) {
        try {
            StayLinkMessage message = objectMapper.readValue(payload, StayLinkMessage.class);
            log.info("StayLink message {} for {}", message.getMessageType(), message.getClientReference());

            Optional<Booking> found = bookingRepository.findByBookingReference(message.getClientReference());
            if (found.isEmpty()) {
                log.warn("StayLink message for unknown booking {}", message.getClientReference());
                return;
            }
            Booking booking = found.get();

            switch (message.getMessageType()) {
                case "BOOKING_CONFIRMED" -> {
                    booking.setStatus(BookingStatus.CONFIRMED);
                    booking.setSupplierReference(message.getSupplierReference());
                    int points = PointsCalculator.pointsForSpend(booking.getTotalPrice());
                    loyaltyService.awardPoints(booking.getCustomer().getEmail(), booking.getBookingReference(),
                            points, "Hotel booking confirmed");
                    booking.setPointsEarned(points);
                }
                case "BOOKING_REJECTED" -> {
                    booking.setStatus(BookingStatus.REJECTED);
                    if (MoneyUtils.isPositive(booking.getAmountPaid())) {
                        Refund refund = new Refund();
                        refund.setBookingId(booking.getId());
                        refund.setBookingReference(booking.getBookingReference());
                        refund.setAmount(booking.getAmountPaid());
                        refund.setReason("StayLink rejected booking: " + message.getReason());
                        refund.setCreatedAt(LocalDateTime.now());
                        refundRepository.save(refund);
                    }
                }
                case "BOOKING_CANCELLED" -> {
                    int refundPercent = CancellationRules.refundPercentage(booking.getCheckInDate());
                    BigDecimal refundAmount = MoneyUtils.percentageOf(booking.getAmountPaid(), refundPercent);
                    booking.setStatus(BookingStatus.CANCELLED);
                    booking.setCancelledAt(LocalDateTime.now());
                    booking.setCancellationReason("Cancelled by StayLink: " + message.getReason());
                    if (MoneyUtils.isPositive(refundAmount)) {
                        Refund refund = new Refund();
                        refund.setBookingId(booking.getId());
                        refund.setBookingReference(booking.getBookingReference());
                        refund.setAmount(refundAmount);
                        refund.setReason("StayLink cancellation (" + refundPercent + "%)");
                        refund.setCreatedAt(LocalDateTime.now());
                        refundRepository.save(refund);
                    }
                }
                default -> log.warn("Ignoring StayLink message type {}", message.getMessageType());
            }
            bookingRepository.save(booking);
        } catch (Exception e) {
            log.error("Could not process StayLink message: {}", payload, e);
        }
    }
}
