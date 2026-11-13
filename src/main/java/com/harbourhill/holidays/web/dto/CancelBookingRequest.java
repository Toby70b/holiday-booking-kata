package com.harbourhill.holidays.web.dto;

import lombok.Data;

@Data
public class CancelBookingRequest {

    private String reason;
    private String cancelledBy;
}
