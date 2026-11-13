package com.harbourhill.holidays.repository;

import com.harbourhill.holidays.model.DiscountCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface DiscountCodeRepository extends JpaRepository<DiscountCode, Long> {

    Optional<DiscountCode> findByCodeIgnoreCase(String code);

    @Query("select d from DiscountCode d where upper(d.code) = upper(:code) "
            + "and d.active = true "
            + "and d.validFrom <= :onDate and d.validTo >= :onDate "
            + "and (d.maxRedemptions is null or d.timesRedeemed < d.maxRedemptions)")
    Optional<DiscountCode> findRedeemableCode(@Param("code") String code, @Param("onDate") LocalDate onDate);
}
