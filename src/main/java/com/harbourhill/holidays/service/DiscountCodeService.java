package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.DiscountCode;
import com.harbourhill.holidays.model.DiscountCodeRedemption;
import com.harbourhill.holidays.model.DiscountType;
import com.harbourhill.holidays.repository.DiscountCodeRedemptionRepository;
import com.harbourhill.holidays.repository.DiscountCodeRepository;
import com.harbourhill.holidays.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiscountCodeService {

    private final DiscountCodeRepository discountCodeRepository;
    private final DiscountCodeRedemptionRepository redemptionRepository;

    public BigDecimal calculateDiscount(String code, Long customerId, BigDecimal price) {
        return calculateDiscount(code, customerId, price, LocalDate.now());
    }

    public BigDecimal calculateDiscount(String code, Long customerId, BigDecimal price, LocalDate onDate) {
        DiscountCode discountCode = discountCodeRepository.findRedeemableCode(code.trim(), onDate)
                .orElseThrow(() -> new DiscountCodeException("Discount code " + code + " is not valid"));

        if (discountCode.getMinimumSpend() != null && price.compareTo(discountCode.getMinimumSpend()) < 0) {
            throw new DiscountCodeException("Discount code " + code + " requires a minimum spend of £"
                    + discountCode.getMinimumSpend());
        }
        if (customerId != null && redemptionRepository.existsByDiscountCodeIdAndCustomerId(discountCode.getId(), customerId)) {
            throw new DiscountCodeException("Discount code " + code + " has already been used");
        }
        return MoneyUtils.discountFor(discountCode, price);
    }

    @Transactional
    public void recordRedemption(String code, Long customerId, Long bookingId) {
        DiscountCode discountCode = discountCodeRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new DiscountCodeException("Discount code " + code + " is not valid"));
        discountCode.setTimesRedeemed(discountCode.getTimesRedeemed() + 1);
        discountCodeRepository.save(discountCode);

        DiscountCodeRedemption redemption = new DiscountCodeRedemption();
        redemption.setDiscountCodeId(discountCode.getId());
        redemption.setCustomerId(customerId);
        redemption.setBookingId(bookingId);
        redemption.setRedeemedAt(LocalDateTime.now());
        redemptionRepository.save(redemption);
    }

    @Transactional
    public void releaseRedemption(Long bookingId) {
        redemptionRepository.findByBookingId(bookingId).ifPresent(redemption -> {
            discountCodeRepository.findById(redemption.getDiscountCodeId()).ifPresent(discountCode -> {
                discountCode.setTimesRedeemed(Math.max(0, discountCode.getTimesRedeemed() - 1));
                discountCodeRepository.save(discountCode);
            });
            redemptionRepository.delete(redemption);
            log.info("Released discount code redemption for booking id {}", bookingId);
        });
    }

    @Transactional
    public DiscountCode create(DiscountCode discountCode) {
        if (discountCode.getCode() == null || discountCode.getCode().isBlank()) {
            throw new BookingValidationException("Code is required");
        }
        if (discountCode.getDiscountType() == null || discountCode.getAmount() == null
                || discountCode.getAmount().signum() <= 0) {
            throw new BookingValidationException("Discount type and a positive amount are required");
        }
        if (discountCode.getDiscountType() == DiscountType.PERCENTAGE
                && discountCode.getAmount().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BookingValidationException("Percentage discounts cannot exceed 100");
        }
        if (discountCode.getValidFrom() == null || discountCode.getValidTo() == null
                || discountCode.getValidTo().isBefore(discountCode.getValidFrom())) {
            throw new BookingValidationException("A valid date range is required");
        }
        if (discountCodeRepository.findByCodeIgnoreCase(discountCode.getCode()).isPresent()) {
            throw new BookingStateException("Discount code " + discountCode.getCode() + " already exists");
        }
        discountCode.setCode(discountCode.getCode().trim().toUpperCase());
        discountCode.setTimesRedeemed(0);
        discountCode.setActive(true);
        discountCode.setCreatedAt(LocalDateTime.now());
        return discountCodeRepository.save(discountCode);
    }

    public DiscountCode get(String code) {
        return discountCodeRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new DiscountCodeException("Discount code " + code + " not found"));
    }

    public List<DiscountCode> all() {
        return discountCodeRepository.findAll();
    }

    @Transactional
    public DiscountCode deactivate(String code) {
        DiscountCode discountCode = get(code);
        discountCode.setActive(false);
        return discountCodeRepository.save(discountCode);
    }
}
