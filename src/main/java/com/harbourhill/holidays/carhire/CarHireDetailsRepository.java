package com.harbourhill.holidays.carhire;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CarHireDetailsRepository extends JpaRepository<CarHireDetails, Long> {

    Optional<CarHireDetails> findByBookingId(Long bookingId);
}
