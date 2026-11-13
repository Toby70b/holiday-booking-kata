package com.harbourhill.holidays.carhire;

import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.util.MoneyUtils;

import java.time.LocalDateTime;

public final class CarHireMapper {

    private CarHireMapper() {
    }

    public static CarHireDetails toDetails(Booking booking, DriveAwayRentalResponse rental) {
        CarHireDetails details = new CarHireDetails();
        details.setBookingId(booking.getId());
        details.setPickupLocationCode(booking.getPickupDepot());
        details.setReturnLocationCode(booking.getDropoffDepot());
        details.setPickupDate(booking.getCheckInDate());
        details.setReturnDate(booking.getCheckOutDate());
        details.setVehicleGroup(VehicleGroup.fromName(booking.getVehicleGroup()));
        details.setDriverAge(booking.getDriverAge());
        details.setYoungDriver(CarHirePricing.isYoungDriver(booking.getDriverAge()));
        details.setDailyRatePence(MoneyUtils.toPence(rental.getDailyRate()));
        details.setSupplierRentalId(rental.getRentalId());
        details.setCreatedAt(LocalDateTime.now());
        return details;
    }

    public static CarHireDetails fromBooking(Booking booking) {
        CarHireDetails details = new CarHireDetails();
        details.setBookingId(booking.getId());
        details.setPickupLocationCode(booking.getPickupDepot());
        details.setReturnLocationCode(booking.getDropoffDepot());
        details.setPickupDate(booking.getCheckInDate());
        details.setReturnDate(booking.getCheckOutDate());
        details.setVehicleGroup(VehicleGroup.fromName(booking.getVehicleGroup()));
        details.setDriverAge(booking.getDriverAge());
        details.setYoungDriver(booking.getDriverAge() != null && CarHirePricing.isYoungDriver(booking.getDriverAge()));
        details.setSupplierRentalId(booking.getSupplierReference());
        details.setCreatedAt(booking.getCreatedAt());
        return details;
    }
}
