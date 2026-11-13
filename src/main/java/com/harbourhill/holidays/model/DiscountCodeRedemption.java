package com.harbourhill.holidays.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "discount_code_redemptions")
@Getter
@Setter
@NoArgsConstructor
public class DiscountCodeRedemption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long discountCodeId;

    private Long customerId;

    private Long bookingId;

    private LocalDateTime redeemedAt;
}
