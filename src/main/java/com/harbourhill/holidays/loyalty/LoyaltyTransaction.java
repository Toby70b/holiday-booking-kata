package com.harbourhill.holidays.loyalty;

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
@Table(name = "loyalty_transactions")
@Getter
@Setter
@NoArgsConstructor
public class LoyaltyTransaction {

    public static final String EARN = "EARN";
    public static final String REDEEM = "REDEEM";
    public static final String REVERSAL = "REVERSAL";
    public static final String REINSTATE = "REINSTATE";
    public static final String ADJUSTMENT = "ADJUSTMENT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long accountId;

    private String bookingReference;

    private String transactionType;

    private int points;

    private String description;

    private String createdBy;

    private LocalDateTime createdAt;
}
