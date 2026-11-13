package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.Refund;
import com.harbourhill.holidays.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RefundService {

    private final RefundRepository refundRepository;

    @Transactional
    public Refund createRefund(Booking booking, BigDecimal amount, String reason) {
        Refund refund = new Refund();
        refund.setBookingId(booking.getId());
        refund.setBookingReference(booking.getBookingReference());
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setStatus(Refund.STATUS_PENDING);
        refund.setCreatedAt(LocalDateTime.now());
        return refundRepository.save(refund);
    }

    public List<Refund> findByStatus(String status) {
        return refundRepository.findByStatusOrderByCreatedAtAsc(status.toUpperCase());
    }

    public List<Refund> findForBooking(String bookingReference) {
        return refundRepository.findByBookingReferenceOrderByCreatedAtAsc(bookingReference);
    }

    @Transactional
    public Refund markPaid(Long refundId, String paidBy) {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Refund " + refundId + " not found"));
        if (Refund.STATUS_PAID.equals(refund.getStatus())) {
            throw new BookingStateException("Refund " + refundId + " has already been paid");
        }
        refund.setStatus(Refund.STATUS_PAID);
        refund.setPaidAt(LocalDateTime.now());
        refund.setPaidBy(paidBy);
        return refundRepository.save(refund);
    }
}
