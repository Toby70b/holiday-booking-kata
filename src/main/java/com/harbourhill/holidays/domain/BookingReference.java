package com.harbourhill.holidays.domain;

import com.harbourhill.holidays.util.BookingReferenceGenerator;
import lombok.Getter;

@Getter
public class BookingReference {
    private final String reference;

    private BookingReference(String reference) {
        this.reference = reference;
    }

    public static BookingReference hotelReference(){
        String hotelReference = BookingReferenceGenerator.hotelReference();
        return new BookingReference(hotelReference);
    }
}
