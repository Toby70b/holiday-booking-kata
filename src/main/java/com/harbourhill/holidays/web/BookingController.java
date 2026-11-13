package com.harbourhill.holidays.web;

import com.harbourhill.holidays.config.BookingProperties;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.BookingHistory;
import com.harbourhill.holidays.model.BookingNote;
import com.harbourhill.holidays.model.BookingType;
import com.harbourhill.holidays.service.BookingQueryService;
import com.harbourhill.holidays.service.BookingService;
import com.harbourhill.holidays.service.CancellationService;
import com.harbourhill.holidays.util.DateUtils;
import com.harbourhill.holidays.web.dto.BookingSummary;
import com.harbourhill.holidays.web.dto.CancelBookingRequest;
import com.harbourhill.holidays.web.dto.CancellationResponse;
import com.harbourhill.holidays.web.dto.CreateBookingRequest;
import com.harbourhill.holidays.web.dto.ErrorResponse;
import com.harbourhill.holidays.web.dto.NoteRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final CancellationService cancellationService;
    private final BookingQueryService bookingQueryService;
    private final BookingProperties bookingProperties;

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody CreateBookingRequest request) {
        if (!BookingType.CAR.name().equalsIgnoreCase(request.getBookingType())) {
            if (request.getHotelId() == null) {
                return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED", "hotelId is required"));
            }
            long nights = DateUtils.nightsBetween(request.getCheckInDate(), request.getCheckOutDate());
            if (nights > bookingProperties.getBooking().getMaxNights()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED",
                        "Maximum stay is " + bookingProperties.getBooking().getMaxNights() + " nights"));
            }
        }
        if (request.getPointsToRedeem() != null && request.getPointsToRedeem() < 0) {
            return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED", "pointsToRedeem cannot be negative"));
        }
        Booking booking = bookingService.createBooking(request);
        return ResponseEntity.ok(booking);
    }

    @GetMapping("/{bookingReference}")
    public Booking get(@PathVariable String bookingReference) {
        return bookingService.getBooking(bookingReference);
    }

    @GetMapping
    public List<BookingSummary> search(@RequestParam String email) {
        return bookingQueryService.forEmail(email);
    }

    @PostMapping("/{bookingReference}/cancel")
    public CancellationResponse cancel(@PathVariable String bookingReference,
                                       @RequestBody(required = false) CancelBookingRequest request) {
        String reason = request == null ? null : request.getReason();
        String cancelledBy = request == null || request.getCancelledBy() == null ? "web" : request.getCancelledBy();
        return cancellationService.cancel(bookingReference, reason, cancelledBy);
    }

    @GetMapping("/{bookingReference}/history")
    public List<BookingHistory> history(@PathVariable String bookingReference) {
        return bookingService.history(bookingReference);
    }

    @PostMapping("/{bookingReference}/notes")
    public BookingNote addNote(@PathVariable String bookingReference, @RequestBody NoteRequest request) {
        return bookingService.addNote(bookingReference, request.getAuthor(), request.getText());
    }

    @GetMapping("/{bookingReference}/notes")
    public List<BookingNote> notes(@PathVariable String bookingReference) {
        return bookingService.notes(bookingReference);
    }
}
