package com.harbourhill.holidays.supplier.staylink;

import lombok.Data;

@Data
public class StayLinkBookingRequest {

    private String partnerId;
    private String clientReference;
    private String hotelCode;
    private String checkIn;
    private String checkOut;
    private int guests;
    private String leadGuestName;
}
