package com.harbourhill.holidays.service;

import com.harbourhill.holidays.carhire.DriveAwayClient;
import com.harbourhill.holidays.config.BookingProperties;
import com.harbourhill.holidays.loyalty.LoyaltyService;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.BookingHistory;
import com.harbourhill.holidays.model.BookingStatus;
import com.harbourhill.holidays.model.BookingType;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.repository.BookingHistoryRepository;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.supplier.roomvista.RoomvistaClient;
import com.harbourhill.holidays.supplier.staylink.StayLinkClient;
import com.harbourhill.holidays.util.DateUtils;
import com.harbourhill.holidays.util.MoneyUtils;
import com.harbourhill.holidays.web.dto.CancellationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CancellationService {

    private final BookingRepository bookingRepository;
    private final BookingHistoryRepository bookingHistoryRepository;
    private final BookingProperties bookingProperties;
    private final RefundService refundService;
    private final LoyaltyService loyaltyService;
    private final RoomvistaClient roomvistaClient;
    private final StayLinkClient stayLinkClient;
    private final DriveAwayClient driveAwayClient;

    @Transactional
    public CancellationResponse cancel(String bookingReference, String reason, String cancelledBy) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(() -> new BookingNotFoundException(bookingReference));

        if (!BookingStatus.CANCELLABLE.contains(booking.getStatus())) {
            throw new BookingStateException("Booking " + bookingReference + " cannot be cancelled in status "
                    + booking.getStatus());
        }
        if (!booking.getCheckInDate().isAfter(java.time.LocalDate.now().minusDays(1))) {
            throw new BookingStateException("Booking " + bookingReference + " has already started");
        }

        int refundPercent = refundPercentage(booking);

        if (booking.getBookingType() == BookingType.CAR) {
            driveAwayClient.cancelRental(booking.getSupplierReference());
        } else if (Suppliers.ROOMVISTA.equals(booking.getSupplierCode())) {
            roomvistaClient.cancelReservation(booking.getSupplierReference());
        } else if (Suppliers.STAYLINK.equals(booking.getSupplierCode())) {
            String stayLinkReference = booking.getSupplierReference() != null
                    ? booking.getSupplierReference() : booking.getSupplierRequestId();
            stayLinkClient.requestCancellation(stayLinkReference, booking.getBookingReference());
        }

        BigDecimal refundAmount = MoneyUtils.percentageOf(booking.getAmountPaid(), refundPercent);
        String oldStatus = booking.getStatus();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancellationReason(reason == null ? "Customer request" : reason);

        if (MoneyUtils.isPositive(refundAmount)) {
            refundService.createRefund(booking, refundAmount, "Customer cancellation (" + refundPercent + "%)");
        }

        String email = booking.getCustomer().getEmail();
        int pointsReversed = booking.getPointsEarned() == null ? 0 : booking.getPointsEarned();
        if (pointsReversed > 0) {
            loyaltyService.reversePoints(email, bookingReference, pointsReversed, "Booking cancelled");
        }
        int pointsReturned = booking.getPointsRedeemed() == null ? 0 : booking.getPointsRedeemed();
        if (pointsReturned > 0) {
            loyaltyService.reinstatePoints(email, bookingReference, pointsReturned, "Booking cancelled");
        }

        bookingRepository.save(booking);
        bookingHistoryRepository.save(new BookingHistory(booking.getId(), oldStatus, BookingStatus.CANCELLED,
                cancelledBy, booking.getCancellationReason()));
        log.info("Booking {} cancelled, refund {}% = {}", bookingReference, refundPercent, refundAmount);

        CancellationResponse response = new CancellationResponse();
        response.setBookingReference(bookingReference);
        response.setStatus(booking.getStatus());
        response.setRefundPercentage(refundPercent);
        response.setRefundAmount(refundAmount);
        response.setPointsReversed(pointsReversed);
        response.setPointsReturned(pointsReturned);
        return response;
    }

    int refundPercentage(Booking booking) {
        long daysBeforeArrival = DateUtils.daysUntil(booking.getCheckInDate());
        if (booking.getBookingType() == BookingType.CAR) {
            return daysBeforeArrival >= 2 ? 100 : 0;
        }
        if (booking.getHotel() != null && booking.getHotel().isNonRefundable()) {
            return 0;
        }
        BookingProperties.Cancellation policy = bookingProperties.getCancellation();
        if (daysBeforeArrival >= policy.getFullRefundDays()) {
            return 100;
        }
        if (daysBeforeArrival >= policy.getPartialRefundDays()) {
            return policy.getPartialRefundPercent();
        }
        return 0;
    }
}
