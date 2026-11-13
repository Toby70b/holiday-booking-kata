package com.harbourhill.holidays.carhire;

import com.harbourhill.holidays.model.Booking;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @deprecated car hire is booked through {@code /api/bookings}; this controller remains for the original car hire page.
 */
@Deprecated
@RestController
@RequestMapping("/api/car-hire/bookings")
@RequiredArgsConstructor
public class CarHireController {

    private final CarHireService carHireService;

    @PostMapping
    public Booking book(@RequestBody CarHireRequest request) {
        return carHireService.bookCarHire(request);
    }

    @GetMapping("/{bookingReference}")
    public CarHireDetails get(@PathVariable String bookingReference) {
        return carHireService.getCarHire(bookingReference);
    }

    @DeleteMapping("/{bookingReference}")
    public Booking cancel(@PathVariable String bookingReference) {
        return carHireService.cancelCarHire(bookingReference);
    }
}
