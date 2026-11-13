package com.harbourhill.holidays.web.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CancellationResponse {

    private String bookingReference;
    private String status;
    private int refundPercentage;
    private BigDecimal refundAmount;
    private int pointsReversed;
    private int pointsReturned;
}
