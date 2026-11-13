package com.harbourhill.holidays.supplier.roomvista;

import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.service.NoAvailabilityException;
import com.harbourhill.holidays.service.SupplierException;
import com.harbourhill.holidays.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class RoomvistaClient {

    private final RestTemplate restTemplate;

    public RoomvistaClient(@Qualifier("roomvistaRestTemplate") RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public RoomvistaReservationResponse createReservation(Booking booking, Hotel hotel) {
        RoomvistaReservationRequest request = new RoomvistaReservationRequest();
        request.setHotelCode(hotel.getSupplierHotelCode());
        request.setArrival(DateUtils.toUkFormat(booking.getCheckInDate()));
        request.setNights((int) booking.getNights());
        request.setAdults(booking.getGuests());
        request.setLeadName(booking.getLeadGuestName());
        request.setClientRef(booking.getBookingReference());

        try {
            RoomvistaReservationResponse response =
                    restTemplate.postForObject("/reservations", request, RoomvistaReservationResponse.class);
            if (response == null || response.getConfirmationNumber() == null) {
                throw new SupplierException(Suppliers.ROOMVISTA, "Empty response from Roomvista");
            }
            log.info("Roomvista reservation {} for {} result {}", response.getConfirmationNumber(),
                    booking.getBookingReference(), response.getResult());
            return response;
        } catch (HttpClientErrorException.Conflict e) {
            throw new NoAvailabilityException(Suppliers.ROOMVISTA, booking.getBookingReference(),
                    "The hotel has no availability for the selected dates");
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.ROOMVISTA, "Roomvista reservation failed: " + e.getMessage(), e);
        }
    }

    public void cancelReservation(String confirmationNumber) {
        try {
            restTemplate.delete("/reservations/{confirmationNumber}", confirmationNumber);
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.ROOMVISTA, "Roomvista cancellation failed for " + confirmationNumber, e);
        }
    }
}
