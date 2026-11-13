package com.harbourhill.holidays.supplier.staylink;

import com.harbourhill.holidays.config.SupplierProperties;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.service.SupplierException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Slf4j
@Component
public class StayLinkClient {

    private final RestClient restClient;
    private final String partnerId;

    public StayLinkClient(SupplierProperties supplierProperties, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(supplierProperties.getStaylink().getBaseUrl()).build();
        this.partnerId = supplierProperties.getStaylink().getPartnerId();
    }

    public StayLinkAcknowledgement requestBooking(Booking booking, Hotel hotel) {
        StayLinkBookingRequest request = new StayLinkBookingRequest();
        request.setPartnerId(partnerId);
        request.setClientReference(booking.getBookingReference());
        request.setHotelCode(hotel.getSupplierHotelCode());
        request.setCheckIn(booking.getCheckInDate().toString());
        request.setCheckOut(booking.getCheckOutDate().toString());
        request.setGuests(booking.getGuests());
        request.setLeadGuestName(booking.getLeadGuestName());
        try {
            StayLinkAcknowledgement ack = restClient.post()
                    .uri("/booking-requests")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(StayLinkAcknowledgement.class);
            log.info("StayLink accepted booking request {} for {}", ack == null ? null : ack.getRequestId(),
                    booking.getBookingReference());
            return ack;
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.STAYLINK, "StayLink booking request failed", e);
        }
    }

    public void requestCancellation(String stayLinkReference, String clientReference) {
        try {
            restClient.post()
                    .uri("/bookings/{reference}/cancellation-requests", stayLinkReference)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("partnerId", partnerId, "clientReference", clientReference, "reason", "CUSTOMER_REQUEST"))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.STAYLINK, "StayLink cancellation request failed for " + clientReference, e);
        }
    }
}
