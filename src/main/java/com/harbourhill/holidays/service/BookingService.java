package com.harbourhill.holidays.service;

import com.harbourhill.holidays.carhire.CarHireService;
import com.harbourhill.holidays.loyalty.LoyaltyService;
import com.harbourhill.holidays.loyalty.PointsCalculator;
import com.harbourhill.holidays.model.Booking;
import com.harbourhill.holidays.model.BookingHistory;
import com.harbourhill.holidays.model.BookingNote;
import com.harbourhill.holidays.model.BookingStatus;
import com.harbourhill.holidays.model.BookingType;
import com.harbourhill.holidays.model.Customer;
import com.harbourhill.holidays.model.Hotel;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.repository.BookingHistoryRepository;
import com.harbourhill.holidays.repository.BookingNoteRepository;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.repository.CustomerRepository;
import com.harbourhill.holidays.supplier.roomvista.RoomvistaClient;
import com.harbourhill.holidays.supplier.roomvista.RoomvistaReservationResponse;
import com.harbourhill.holidays.supplier.staylink.StayLinkAcknowledgement;
import com.harbourhill.holidays.supplier.staylink.StayLinkClient;
import com.harbourhill.holidays.domain.util.BookingReferenceGenerator;
import com.harbourhill.holidays.util.MoneyUtils;
import com.harbourhill.holidays.web.dto.CreateBookingRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final BookingHistoryRepository bookingHistoryRepository;
    private final BookingNoteRepository bookingNoteRepository;
    private final HotelService hotelService;
    private final BookingValidator bookingValidator;
    private final PricingService pricingService;
    private final DiscountCodeService discountCodeService;
    private final LoyaltyService loyaltyService;
    private final RefundService refundService;
    private final RoomvistaClient roomvistaClient;
    private final StayLinkClient stayLinkClient;
    private final CarHireService carHireService;

    @Transactional(noRollbackFor = NoAvailabilityException.class)
    public Booking createBooking(CreateBookingRequest request) {
        if (BookingType.CAR.name().equalsIgnoreCase(request.getBookingType())) {
            return carHireService.createFromBookingRequest(request);
        }

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new BookingValidationException("Unknown customer " + request.getCustomerId()));
        Hotel hotel = hotelService.getActiveHotel(request.getHotelId());
        bookingValidator.validateHotelBooking(request, hotel);

        Booking booking = new Booking();
        booking.setBookingReference(BookingReferenceGenerator.hotelReference());
        booking.setBookingType(BookingType.HOTEL);
        booking.setCustomer(customer);
        booking.setHotel(hotel);
        booking.setSupplierCode(hotel.getSupplierCode());
        booking.setCheckInDate(request.getCheckInDate());
        booking.setCheckOutDate(request.getCheckOutDate());
        booking.setGuests(request.getGuests());
        booking.setLeadGuestName(request.getLeadGuestName() != null && !request.getLeadGuestName().isBlank()
                ? request.getLeadGuestName() : customer.getFullName());

        pricingService.priceHotelBooking(booking, hotel, request.getDiscountCode(), request.getPointsToRedeem());

        booking.setStatus(BookingStatus.PENDING);
        booking = bookingRepository.save(booking);
        recordHistory(booking, null, BookingStatus.PENDING, "web", null);

        if (Suppliers.ROOMVISTA.equals(hotel.getSupplierCode())) {
            try {
                RoomvistaReservationResponse response = roomvistaClient.createReservation(booking, hotel);
                booking.setSupplierReference(response.getConfirmationNumber());
                booking.setStatus(BookingStatus.CONFIRMED);
                recordHistory(booking, BookingStatus.PENDING, BookingStatus.CONFIRMED, "web",
                        "Roomvista " + response.getResult());
            } catch (NoAvailabilityException e) {
                booking.setStatus(BookingStatus.FAILED);
                bookingRepository.save(booking);
                recordHistory(booking, BookingStatus.PENDING, BookingStatus.FAILED, "web", e.getMessage());
                throw e;
            }
        } else if (Suppliers.STAYLINK.equals(hotel.getSupplierCode())) {
            StayLinkAcknowledgement ack = stayLinkClient.requestBooking(booking, hotel);
            booking.setSupplierRequestId(ack.getRequestId());
        } else {
            throw new SupplierException(hotel.getSupplierCode(), "Unsupported hotel supplier " + hotel.getSupplierCode());
        }

        if (booking.getDiscountCode() != null) {
            discountCodeService.recordRedemption(booking.getDiscountCode(), customer.getId(), booking.getId());
        }
        if (booking.getPointsRedeemed() != null && booking.getPointsRedeemed() > 0) {
            loyaltyService.redeemPoints(customer.getEmail(), booking.getBookingReference(), booking.getPointsRedeemed());
        }
        if (BookingStatus.CONFIRMED.equals(booking.getStatus())) {
            int earned = loyaltyService.awardPoints(customer.getEmail(), booking.getBookingReference(),
                    PointsCalculator.pointsForSpend(booking.getAmountPaid()), "Hotel booking confirmed");
            booking.setPointsEarned(earned);
        }
        log.info("Booking {} created with status {}", booking.getBookingReference(), booking.getStatus());
        return bookingRepository.save(booking);
    }

    public Booking getBooking(String bookingReference) {
        return bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(() -> new BookingNotFoundException(bookingReference));
    }

    @Transactional
    public Booking confirmManually(String bookingReference, String supplierReference, String agent) {
        Booking booking = getBooking(bookingReference);
        if (!BookingStatus.PENDING.equals(booking.getStatus()) && !BookingStatus.CONFIRMED.equals(booking.getStatus())) {
            throw new BookingStateException("Booking " + bookingReference + " is " + booking.getStatus());
        }
        if (supplierReference == null || supplierReference.isBlank()) {
            throw new BookingValidationException("Supplier reference is required");
        }
        String oldStatus = booking.getStatus();
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setSupplierReference(supplierReference);
        recordHistory(booking, oldStatus, BookingStatus.CONFIRMED, agent, "Confirmed manually, supplier ref " + supplierReference);
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking failManually(String bookingReference, String reason, String agent) {
        Booking booking = getBooking(bookingReference);
        if (!BookingStatus.PENDING.equals(booking.getStatus()) && !BookingStatus.CONFIRMED.equals(booking.getStatus())) {
            throw new BookingStateException("Booking " + bookingReference + " is " + booking.getStatus());
        }
        String oldStatus = booking.getStatus();
        booking.setStatus(BookingStatus.FAILED);
        booking.setCancellationReason(reason);
        if (MoneyUtils.isPositive(booking.getAmountPaid())) {
            refundService.createRefund(booking, booking.getAmountPaid(), "Booking failed: " + reason);
        }
        discountCodeService.releaseRedemption(booking.getId());
        String email = booking.getCustomer().getEmail();
        if (booking.getPointsRedeemed() != null && booking.getPointsRedeemed() > 0) {
            loyaltyService.reinstatePoints(email, bookingReference, booking.getPointsRedeemed(), "Booking failed");
        }
        if (booking.getPointsEarned() != null && booking.getPointsEarned() > 0) {
            loyaltyService.reversePoints(email, bookingReference, booking.getPointsEarned(), "Booking failed");
            booking.setPointsEarned(0);
        }
        recordHistory(booking, oldStatus, BookingStatus.FAILED, agent, reason);
        return bookingRepository.save(booking);
    }

    public List<Booking> pendingBookings() {
        return bookingRepository.findByStatusOrderByCreatedAtAsc(BookingStatus.PENDING);
    }

    public List<BookingHistory> history(String bookingReference) {
        Booking booking = getBooking(bookingReference);
        return bookingHistoryRepository.findByBookingIdOrderByChangedAtAscIdAsc(booking.getId());
    }

    @Transactional
    public BookingNote addNote(String bookingReference, String author, String text) {
        Booking booking = getBooking(bookingReference);
        if (text == null || text.isBlank()) {
            throw new BookingValidationException("Note text is required");
        }
        BookingNote note = new BookingNote();
        note.setBookingId(booking.getId());
        note.setAuthor(author == null ? "unknown" : author);
        note.setText(text);
        note.setCreatedAt(LocalDateTime.now());
        return bookingNoteRepository.save(note);
    }

    public List<BookingNote> notes(String bookingReference) {
        return bookingNoteRepository.findByBookingIdOrderByCreatedAtAsc(getBooking(bookingReference).getId());
    }

    void recordHistory(Booking booking, String oldStatus, String newStatus, String changedBy, String note) {
        bookingHistoryRepository.save(new BookingHistory(booking.getId(), oldStatus, newStatus, changedBy, note));
    }
}
