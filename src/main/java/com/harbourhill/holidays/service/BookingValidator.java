package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.util.DateUtils;
import com.harbourhill.holidays.web.dto.CreateBookingRequest;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class BookingValidator {

    private static final int MAX_STAY_NIGHTS = 30;

    public void validateHotelBooking(CreateBookingRequest request, Hotel hotel) {
        if (request.getCheckInDate() == null || request.getCheckOutDate() == null) {
            throw new BookingValidationException("Check-in and check-out dates are required");
        }
        if (!request.getCheckInDate().isAfter(LocalDate.now())) {
            throw new BookingValidationException("Check-in date must be in the future");
        }
        long nights = DateUtils.nightsBetween(request.getCheckInDate(), request.getCheckOutDate());
        if (nights < 1) {
            throw new BookingValidationException("Check-out must be after check-in");
        }
        if (nights > MAX_STAY_NIGHTS) {
            throw new BookingValidationException("Stays longer than " + MAX_STAY_NIGHTS + " nights must be booked by phone");
        }
        int guests = request.getGuests() == null ? 0 : request.getGuests();
        if (guests < 1) {
            throw new BookingValidationException("At least one guest is required");
        }
        if (hotel.getMaxGuests() != null && guests > hotel.getMaxGuests()) {
            throw new BookingValidationException(hotel.getName() + " allows a maximum of " + hotel.getMaxGuests() + " guests per room");
        }
    }
}
