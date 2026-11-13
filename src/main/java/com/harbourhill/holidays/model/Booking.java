package com.harbourhill.holidays.model;

import com.harbourhill.holidays.util.DateUtils;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String bookingReference;

    @Enumerated(EnumType.STRING)
    private BookingType bookingType = BookingType.HOTEL;

    private String status;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "hotel_id")
    private Hotel hotel;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private Integer guests;

    private String leadGuestName;

    private String supplierCode;

    private String supplierReference;

    private String supplierRequestId;

    private BigDecimal totalPrice;

    private String discountCode;

    private BigDecimal discountAmount = BigDecimal.ZERO;

    private Integer pointsRedeemed = 0;

    private Integer pointsEarned = 0;

    private BigDecimal amountPaid;

    private String currency = "GBP";

    private String pickupDepot;

    private String dropoffDepot;

    private String vehicleGroup;

    private Integer driverAge;

    private Long parentBookingId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime cancelledAt;

    private String cancellationReason;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Transient
    public long getNights() {
        if (checkInDate == null || checkOutDate == null) {
            return 0;
        }
        return DateUtils.nightsBetween(checkInDate, checkOutDate);
    }

    @Transient
    public boolean isCarHire() {
        return bookingType == BookingType.CAR;
    }
}
