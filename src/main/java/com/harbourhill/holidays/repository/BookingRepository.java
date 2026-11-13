package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    List<Booking> findByParentBookingId(Long parentBookingId);

    List<Booking> findByStatusOrderByCreatedAtAsc(String status);

    @Query("select b from Booking b where b.customer.id = :customerId "
            + "and b.status in ('CONFIRMED', 'BOOKED') "
            + "and b.checkInDate > :cutoff "
            + "order by b.checkInDate")
    List<Booking> findCancellableBookings(@Param("customerId") Long customerId, @Param("cutoff") LocalDate cutoff);

    @Query("select coalesce(sum(b.amountPaid), 0) from Booking b "
            + "where b.status in ('CONFIRMED', 'BOOKED', 'CANCELLED') "
            + "and b.createdAt between :from and :to")
    BigDecimal sumTakings(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(b.discountAmount), 0) from Booking b "
            + "where b.status <> 'FAILED' and b.createdAt between :from and :to")
    BigDecimal sumDiscounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
