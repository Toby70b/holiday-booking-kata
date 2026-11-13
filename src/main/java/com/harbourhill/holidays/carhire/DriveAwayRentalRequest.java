package com.harbourhill.holidays.carhire;

import lombok.Data;

@Data
public class DriveAwayRentalRequest {

    private String accountNumber;
    private String pickupStation;
    private String returnStation;
    private String pickupDate;
    private String returnDate;
    private String carGroup;
    private int driverAge;
    private String customerReference;
}
