package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HotelService {

    private final HotelRepository hotelRepository;

    public List<Hotel> listHotels(String city) {
        if (city != null && !city.isBlank()) {
            return hotelRepository.findByCityIgnoreCaseAndActiveTrue(city);
        }
        return hotelRepository.findByActiveTrueOrderByName();
    }

    public Hotel getActiveHotel(Long hotelId) {
        if (hotelId == null) {
            throw new BookingValidationException("Hotel is required");
        }
        return hotelRepository.findById(hotelId)
                .filter(Hotel::isActive)
                .orElseThrow(() -> new BookingValidationException("Hotel " + hotelId + " is not available"));
    }
}
