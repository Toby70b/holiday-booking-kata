package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.BookingHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingHistoryRepository extends JpaRepository<BookingHistory, Long> {

    List<BookingHistory> findByBookingIdOrderByChangedAtAscIdAsc(Long bookingId);
}
