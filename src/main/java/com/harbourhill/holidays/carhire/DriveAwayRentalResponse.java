package com.harbourhill.holidays.carhire;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DriveAwayRentalResponse {

    private String rentalId;
    private String status;
    private String dailyRate;
    private String currency;
}
