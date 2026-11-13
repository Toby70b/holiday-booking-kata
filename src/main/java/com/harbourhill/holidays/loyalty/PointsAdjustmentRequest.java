package com.harbourhill.holidays.loyalty;

import lombok.Data;

@Data
public class PointsAdjustmentRequest {

    private int points;
    private String reason;
    private String agent;
}
