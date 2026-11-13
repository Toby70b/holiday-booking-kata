package com.harbourhill.holidays.supplier.roomvista;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RoomvistaReservationResponse {

    public static final String RESULT_CONFIRMED = "CONFIRMED";
    public static final String RESULT_ON_REQUEST = "ON_REQUEST";

    private String result;
    private String confirmationNumber;
    private String hotelCode;
    private String message;
}
