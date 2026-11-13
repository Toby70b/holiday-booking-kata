package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.DiscountCodeRedemption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiscountCodeRedemptionRepository extends JpaRepository<DiscountCodeRedemption, Long> {

    boolean existsByDiscountCodeIdAndCustomerId(Long discountCodeId, Long customerId);

    Optional<DiscountCodeRedemption> findByBookingId(Long bookingId);
}
