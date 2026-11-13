package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.util.CancellationRules;
import com.harbourhill.holidays.web.dto.BookingSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingQueryService {

    private final BookingRepository bookingRepository;

    public List<BookingSummary> forCustomer(Long customerId, boolean cancellableOnly) {
        List<Booking> bookings = cancellableOnly
                ? bookingRepository.findCancellableBookings(customerId, LocalDate.now().plusDays(CancellationRules.LATE_CANCELLATION_DAYS))
                : bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        return toSummaries(bookings);
    }

    public List<BookingSummary> forEmail(String email) {
        return toSummaries(bookingRepository.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email));
    }

    private List<BookingSummary> toSummaries(List<Booking> bookings) {
        Set<Long> cancellableIds = bookings.isEmpty() ? Set.of()
                : bookingRepository.findCancellableBookings(bookings.get(0).getCustomer().getId(),
                        LocalDate.now().plusDays(CancellationRules.LATE_CANCELLATION_DAYS))
                .stream().map(Booking::getId).collect(Collectors.toSet());
        Map<Long, String> references = new HashMap<>();
        bookings.forEach(b -> references.put(b.getId(), b.getBookingReference()));

        return bookings.stream().map(booking -> {
            BookingSummary summary = new BookingSummary();
            summary.setBookingReference(booking.getBookingReference());
            summary.setBookingType(booking.getBookingType().name());
            summary.setStatus(booking.getStatus());
            summary.setStartDate(booking.getCheckInDate());
            summary.setEndDate(booking.getCheckOutDate());
            summary.setAmountPaid(booking.getAmountPaid());
            summary.setCancellable(cancellableIds.contains(booking.getId()));
            if (booking.isCarHire()) {
                summary.setDescription(booking.getVehicleGroup() + " car, " + booking.getPickupDepot() + " to " + booking.getDropoffDepot());
                if (booking.getParentBookingId() != null) {
                    summary.setLinkedTo(references.getOrDefault(booking.getParentBookingId(),
                            bookingRepository.findById(booking.getParentBookingId()).map(Booking::getBookingReference).orElse(null)));
                }
            } else {
                summary.setDescription(booking.getHotel().getName() + ", " + booking.getHotel().getCity());
                summary.setFreeCancellationUntil(CancellationRules.freeCancellationUntil(booking.getCheckInDate()));
            }
            return summary;
        }).toList();
    }
}
