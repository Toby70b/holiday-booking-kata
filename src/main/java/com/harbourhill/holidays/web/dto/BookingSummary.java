package com.harbourhill.holidays.web.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class BookingSummary {

    private String bookingReference;
    private String bookingType;
    private String status;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal amountPaid;
    private LocalDate freeCancellationUntil;
    private boolean cancellable;
    private String linkedTo;
}
