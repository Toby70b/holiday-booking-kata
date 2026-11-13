package com.harbourhill.holidays.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateBookingRequest {

    @NotNull
    private Long customerId;

    private String bookingType;

    private Long hotelId;

    @NotNull
    private LocalDate checkInDate;

    @NotNull
    private LocalDate checkOutDate;

    private Integer guests;

    private String leadGuestName;

    private String discountCode;

    private Integer pointsToRedeem;

    private String pickupDepot;

    private String dropoffDepot;

    private String vehicleGroup;

    private Integer driverAge;

    private String parentBookingReference;
}
