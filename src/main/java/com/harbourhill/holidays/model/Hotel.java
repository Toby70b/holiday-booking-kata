package com.harbourhill.holidays.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "hotels")
@Getter
@Setter
@NoArgsConstructor
public class Hotel {

    public static final String RATE_PLAN_FLEX = "FLEX";
    public static final String RATE_PLAN_NON_REFUNDABLE = "NRF";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String city;

    private String country;

    private String supplierCode;

    private String supplierHotelCode;

    private BigDecimal nightlyRate;

    private String ratePlan;

    private Integer maxGuests;

    private boolean active;

    public boolean isNonRefundable() {
        return RATE_PLAN_NON_REFUNDABLE.equals(ratePlan);
    }
}
