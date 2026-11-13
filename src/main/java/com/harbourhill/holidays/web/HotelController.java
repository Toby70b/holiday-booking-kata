package com.harbourhill.holidays.web;

import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.service.HotelService;
import com.harbourhill.holidays.service.PricingService;
import com.harbourhill.holidays.util.CancellationRules;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
public class HotelController {

    private final HotelService hotelService;
    private final PricingService pricingService;

    @GetMapping
    public List<Hotel> list(@RequestParam(required = false) String city) {
        return hotelService.listHotels(city);
    }

    @GetMapping("/{id}")
    public Hotel get(@PathVariable Long id) {
        return hotelService.getActiveHotel(id);
    }

    @GetMapping("/{id}/quote")
    public ResponseEntity<Map<String, Object>> quote(@PathVariable Long id,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        Hotel hotel = hotelService.getActiveHotel(id);
        if (!checkOut.isAfter(checkIn)) {
            return ResponseEntity.badRequest().build();
        }
        Map<String, Object> quote = new LinkedHashMap<>();
        quote.put("hotelId", hotel.getId());
        quote.put("hotelName", hotel.getName());
        quote.put("nights", checkIn.datesUntil(checkOut).count());
        quote.put("nightlyRate", hotel.getNightlyRate());
        quote.put("totalPrice", pricingService.hotelPrice(hotel, checkIn, checkOut));
        quote.put("ratePlan", hotel.getRatePlan());
        quote.put("freeCancellationUntil", hotel.isNonRefundable() ? null : CancellationRules.freeCancellationUntil(checkIn));
        return ResponseEntity.ok(quote);
    }
}
