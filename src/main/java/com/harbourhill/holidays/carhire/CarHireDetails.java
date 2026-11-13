package com.harbourhill.holidays.carhire;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "car_hire_details")
@Getter
@Setter
@NoArgsConstructor
public class CarHireDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bookingId;

    private String pickupLocationCode;

    private String returnLocationCode;

    private LocalDate pickupDate;

    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    private VehicleGroup vehicleGroup;

    private Integer driverAge;

    private boolean youngDriver;

    private Integer dailyRatePence;

    private String supplierRentalId;

    private LocalDateTime createdAt;

    @Transient
    private String bookingReference;

    @Transient
    private String status;
}
