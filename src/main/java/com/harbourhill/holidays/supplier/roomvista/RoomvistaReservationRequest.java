package com.harbourhill.holidays.supplier.roomvista;

import lombok.Data;

@Data
public class RoomvistaReservationRequest {

    private String hotelCode;
    private String arrival;
    private int nights;
    private int adults;
    private String leadName;
    private String clientRef;
}
