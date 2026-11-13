package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatusOrderByCreatedAtAsc(String status);

    List<Refund> findByBookingReferenceOrderByCreatedAtAsc(String bookingReference);

    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.createdAt between :from and :to")
    BigDecimal sumRefunds(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
