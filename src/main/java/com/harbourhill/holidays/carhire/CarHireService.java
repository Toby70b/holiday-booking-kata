package com.harbourhill.holidays.carhire;

import com.harbourhill.holidays.loyalty.InsufficientPointsException;
import com.harbourhill.holidays.loyalty.LoyaltyService;
import com.harbourhill.holidays.loyalty.PointsCalculator;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.BookingStatus;
import com.harbourhill.holidays.model.BookingType;
import com.harbourhill.holidays.model.Customer;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.repository.CustomerRepository;
import com.harbourhill.holidays.service.BookingNotFoundException;
import com.harbourhill.holidays.service.BookingStateException;
import com.harbourhill.holidays.service.BookingValidationException;
import com.harbourhill.holidays.service.DiscountCodeService;
import com.harbourhill.holidays.service.RefundService;
import com.harbourhill.holidays.domain.util.BookingReferenceGenerator;
import com.harbourhill.holidays.util.MoneyUtils;
import com.harbourhill.holidays.web.dto.CreateBookingRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CarHireService {

    private static final String DRIVEAWAY_BOOKED = "BOOKED";

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final CarHireDetailsRepository carHireDetailsRepository;
    private final DriveAwayClient driveAwayClient;
    private final DiscountCodeService discountCodeService;
    private final LoyaltyService loyaltyService;
    private final RefundService refundService;

    @Transactional
    public Booking createFromBookingRequest(CreateBookingRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new BookingValidationException("Unknown customer " + request.getCustomerId()));
        if (request.getDriverAge() == null || request.getDriverAge() < CarHirePricing.MINIMUM_DRIVER_AGE) {
            throw new BookingValidationException("Drivers must be at least " + CarHirePricing.MINIMUM_DRIVER_AGE);
        }
        if (request.getPickupDepot() == null || request.getDropoffDepot() == null) {
            throw new BookingValidationException("Pick-up and drop-off depots are required");
        }
        if (!request.getCheckInDate().isAfter(LocalDate.now())) {
            throw new BookingValidationException("Pick-up date must be in the future");
        }
        if (request.getCheckOutDate().isBefore(request.getCheckInDate())) {
            throw new BookingValidationException("Drop-off date must not be before pick-up date");
        }
        VehicleGroup group = parseGroup(request.getVehicleGroup());

        Booking booking = new Booking();
        booking.setBookingReference(BookingReferenceGenerator.carHireReference());
        booking.setBookingType(BookingType.CAR);
        booking.setCustomer(customer);
        booking.setCheckInDate(request.getCheckInDate());
        booking.setCheckOutDate(request.getCheckOutDate());
        booking.setGuests(1);
        booking.setLeadGuestName(customer.getFullName());
        booking.setPickupDepot(request.getPickupDepot().toUpperCase());
        booking.setDropoffDepot(request.getDropoffDepot().toUpperCase());
        booking.setVehicleGroup(group.name());
        booking.setDriverAge(request.getDriverAge());
        booking.setSupplierCode(Suppliers.DRIVEAWAY);
        if (request.getParentBookingReference() != null) {
            Booking parent = bookingRepository.findByBookingReference(request.getParentBookingReference())
                    .orElseThrow(() -> new BookingNotFoundException(request.getParentBookingReference()));
            booking.setParentBookingId(parent.getId());
        }

        DriveAwayRentalResponse rental = driveAwayClient.createRental(booking.getPickupDepot(), booking.getDropoffDepot(),
                booking.getCheckInDate(), booking.getCheckOutDate(), group, booking.getDriverAge(), booking.getBookingReference());

        int days = CarHirePricing.rentalDays(booking.getCheckInDate(), booking.getCheckOutDate());
        BigDecimal total = MoneyUtils.fromPence(
                CarHirePricing.totalPence(MoneyUtils.toPence(rental.getDailyRate()), days, booking.getDriverAge()));
        booking.setTotalPrice(total);

        BigDecimal discount = BigDecimal.ZERO;
        if (request.getDiscountCode() != null && !request.getDiscountCode().isBlank()) {
            discount = discountCodeService.calculateDiscount(request.getDiscountCode(), customer.getId(), total,
                    booking.getCheckInDate());
            booking.setDiscountCode(request.getDiscountCode().trim().toUpperCase());
        }
        booking.setDiscountAmount(discount);

        int points = request.getPointsToRedeem() == null ? 0 : request.getPointsToRedeem();
        BigDecimal pointsValue = BigDecimal.ZERO;
        if (points > 0) {
            int balance = loyaltyService.balanceFor(customer.getEmail());
            if (balance < points) {
                throw new InsufficientPointsException(customer.getEmail(), points, balance);
            }
            pointsValue = PointsCalculator.valueOfPoints(points).min(total.subtract(discount));
        }
        booking.setPointsRedeemed(points);
        booking.setAmountPaid(total.subtract(discount).subtract(pointsValue));

        booking.setSupplierReference(rental.getRentalId());
        booking.setStatus(rental.getStatus());
        booking = bookingRepository.save(booking);

        carHireDetailsRepository.save(CarHireMapper.toDetails(booking, rental));

        if (booking.getDiscountCode() != null) {
            discountCodeService.recordRedemption(booking.getDiscountCode(), customer.getId(), booking.getId());
        }
        if (points > 0) {
            loyaltyService.redeemPoints(customer.getEmail(), booking.getBookingReference(), points);
        }
        int earned = loyaltyService.awardPoints(customer.getEmail(), booking.getBookingReference(),
                PointsCalculator.pointsForSpend(booking.getAmountPaid()), "Car hire booked");
        booking.setPointsEarned(earned);
        return bookingRepository.save(booking);
    }

    /**
     * @deprecated use {@code POST /api/bookings} with {@code bookingType=CAR}
     */
    @Deprecated
    @Transactional
    public Booking bookCarHire(CarHireRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new BookingValidationException("Unknown customer " + request.getCustomerId()));
        if (request.getPickupDate() == null || request.getDropoffDate() == null) {
            throw new BookingValidationException("Pick-up and drop-off dates are required");
        }
        if (request.getPickupDate().isBefore(LocalDate.now())) {
            throw new BookingValidationException("Pick-up date is in the past");
        }
        VehicleGroup group = parseGroup(request.getVehicleGroup());
        int driverAge = request.getDriverAge() == null ? 30 : request.getDriverAge();

        Booking booking = new Booking();
        booking.setBookingReference(BookingReferenceGenerator.carHireReference());
        booking.setBookingType(BookingType.CAR);
        booking.setCustomer(customer);
        booking.setCheckInDate(request.getPickupDate());
        booking.setCheckOutDate(request.getDropoffDate());
        booking.setGuests(1);
        booking.setLeadGuestName(customer.getFullName());
        booking.setPickupDepot(request.getPickupDepot());
        booking.setDropoffDepot(request.getDropoffDepot());
        booking.setVehicleGroup(group.name());
        booking.setDriverAge(driverAge);
        booking.setSupplierCode(Suppliers.DRIVEAWAY);
        if (request.getHotelBookingReference() != null) {
            bookingRepository.findByBookingReference(request.getHotelBookingReference())
                    .ifPresent(hotelBooking -> booking.setParentBookingId(hotelBooking.getId()));
        }

        DriveAwayRentalResponse rental = driveAwayClient.createRental(request.getPickupDepot(), request.getDropoffDepot(),
                request.getPickupDate(), request.getDropoffDate(), group, driverAge, booking.getBookingReference());

        int days = CarHirePricing.rentalDays(request.getPickupDate(), request.getDropoffDate());
        int totalPence = CarHirePricing.totalPence(MoneyUtils.toPence(rental.getDailyRate()), days, driverAge);
        booking.setTotalPrice(MoneyUtils.fromPence(totalPence));
        booking.setAmountPaid(MoneyUtils.fromPence(totalPence));
        booking.setSupplierReference(rental.getRentalId());
        booking.setStatus(rental.getStatus());
        return bookingRepository.save(booking);
    }

    public CarHireDetails getCarHire(String bookingReference) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .filter(Booking::isCarHire)
                .orElseThrow(() -> new BookingNotFoundException(bookingReference));
        CarHireDetails details = carHireDetailsRepository.findByBookingId(booking.getId())
                .orElseGet(() -> CarHireMapper.fromBooking(booking));
        details.setBookingReference(booking.getBookingReference());
        details.setStatus(booking.getStatus());
        return details;
    }

    @Transactional
    public Booking cancelCarHire(String bookingReference) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .filter(Booking::isCarHire)
                .orElseThrow(() -> new BookingNotFoundException(bookingReference));
        if (!DRIVEAWAY_BOOKED.equals(booking.getStatus())) {
            throw new BookingStateException("Car hire " + bookingReference + " is not active");
        }
        driveAwayClient.cancelRental(booking.getSupplierReference());
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancellationReason("Car hire cancelled");
        if (booking.getCheckInDate().isAfter(LocalDate.now()) && MoneyUtils.isPositive(booking.getAmountPaid())) {
            refundService.createRefund(booking, booking.getAmountPaid(), "Car hire cancelled");
        }
        log.info("Car hire {} cancelled", bookingReference);
        return bookingRepository.save(booking);
    }

    private VehicleGroup parseGroup(String vehicleGroup) {
        try {
            return VehicleGroup.fromName(vehicleGroup);
        } catch (IllegalArgumentException e) {
            throw new BookingValidationException("Unknown vehicle group " + vehicleGroup);
        }
    }
}
