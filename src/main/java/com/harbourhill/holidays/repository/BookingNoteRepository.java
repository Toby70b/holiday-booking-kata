package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.BookingNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingNoteRepository extends JpaRepository<BookingNote, Long> {

    List<BookingNote> findByBookingIdOrderByCreatedAtAsc(Long bookingId);
}
