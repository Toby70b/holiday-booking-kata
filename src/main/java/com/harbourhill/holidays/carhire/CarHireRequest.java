package com.harbourhill.holidays.carhire;

import lombok.Data;

import java.time.LocalDate;

@Data
public class CarHireRequest {

    private Long customerId;
    private String pickupDepot;
    private String dropoffDepot;
    private LocalDate pickupDate;
    private LocalDate dropoffDate;
    private String vehicleGroup;
    private Integer driverAge;
    private String hotelBookingReference;
}
