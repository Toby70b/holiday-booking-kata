package com.harbourhill.holidays.web;

import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.service.BookingService;
import com.harbourhill.holidays.web.dto.OpsActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ops/bookings")
@RequiredArgsConstructor
public class OpsController {

    private final BookingService bookingService;

    @GetMapping("/pending")
    public List<Booking> pending() {
        return bookingService.pendingBookings();
    }

    @PostMapping("/{bookingReference}/confirm")
    public Booking confirm(@PathVariable String bookingReference, @RequestBody OpsActionRequest request) {
        return bookingService.confirmManually(bookingReference, request.getSupplierReference(),
                request.getAgent() == null ? "ops" : request.getAgent());
    }

    @PostMapping("/{bookingReference}/fail")
    public Booking fail(@PathVariable String bookingReference, @RequestBody OpsActionRequest request) {
        return bookingService.failManually(bookingReference, request.getReason(),
                request.getAgent() == null ? "ops" : request.getAgent());
    }
}
