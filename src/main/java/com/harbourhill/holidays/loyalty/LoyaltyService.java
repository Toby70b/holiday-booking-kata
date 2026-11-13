package com.harbourhill.holidays.loyalty;

import com.harbourhill.holidays.service.BookingStateException;
import com.harbourhill.holidays.service.BookingValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoyaltyService {

    private final LoyaltyAccountRepository accountRepository;
    private final LoyaltyTransactionRepository transactionRepository;

    @Transactional
    public LoyaltyAccount enrol(String email) {
        if (email == null || !email.contains("@")) {
            throw new BookingValidationException("A valid email address is required to join Harbour Rewards");
        }
        if (accountRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new BookingStateException(email + " is already a Harbour Rewards member");
        }
        LoyaltyAccount account = new LoyaltyAccount();
        account.setEmail(email.trim().toLowerCase());
        account.setPointsBalance(0);
        account.setEnrolledAt(LocalDateTime.now());
        return accountRepository.save(account);
    }

    public Optional<LoyaltyAccount> findAccount(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return accountRepository.findByEmailIgnoreCase(email);
    }

    public int balanceFor(String email) {
        return findAccount(email).map(LoyaltyAccount::getPointsBalance).orElse(0);
    }

    public List<LoyaltyTransaction> statement(String email) {
        return findAccount(email)
                .map(account -> transactionRepository.findByAccountIdOrderByCreatedAtAscIdAsc(account.getId()))
                .orElse(List.of());
    }

    @Transactional
    public int awardPoints(String email, String bookingReference, int points, String description) {
        Optional<LoyaltyAccount> account = findAccount(email);
        if (account.isEmpty() || points <= 0) {
            return 0;
        }
        post(account.get(), bookingReference, LoyaltyTransaction.EARN, points, description, "system");
        return points;
    }

    @Transactional
    public void redeemPoints(String email, String bookingReference, int points) {
        LoyaltyAccount account = findAccount(email)
                .orElseThrow(() -> new InsufficientPointsException(email, points, 0));
        if (account.getPointsBalance() < points) {
            throw new InsufficientPointsException(email, points, account.getPointsBalance());
        }
        post(account, bookingReference, LoyaltyTransaction.REDEEM, -points, "Points redeemed against booking", "system");
    }

    @Transactional
    public void reversePoints(String email, String bookingReference, int points, String description) {
        findAccount(email).ifPresent(account ->
                post(account, bookingReference, LoyaltyTransaction.REVERSAL, -points, description, "system"));
    }

    @Transactional
    public void reinstatePoints(String email, String bookingReference, int points, String description) {
        findAccount(email).ifPresent(account ->
                post(account, bookingReference, LoyaltyTransaction.REINSTATE, points, description, "system"));
    }

    @Transactional
    public LoyaltyTransaction adjust(String email, int points, String reason, String agent) {
        LoyaltyAccount account = findAccount(email)
                .orElseThrow(() -> new BookingValidationException(email + " is not a Harbour Rewards member"));
        if (reason == null || reason.isBlank()) {
            throw new BookingValidationException("A reason is required for manual points adjustments");
        }
        if (account.getPointsBalance() + points < 0) {
            throw new InsufficientPointsException(email, -points, account.getPointsBalance());
        }
        return post(account, null, LoyaltyTransaction.ADJUSTMENT, points, reason, agent);
    }

    private LoyaltyTransaction post(LoyaltyAccount account, String bookingReference, String type, int points,
                                    String description, String createdBy) {
        account.setPointsBalance(account.getPointsBalance() + points);
        accountRepository.save(account);

        LoyaltyTransaction tx = new LoyaltyTransaction();
        tx.setAccountId(account.getId());
        tx.setBookingReference(bookingReference);
        tx.setTransactionType(type);
        tx.setPoints(points);
        tx.setDescription(description);
        tx.setCreatedBy(createdBy);
        tx.setCreatedAt(LocalDateTime.now());
        log.info("Loyalty {} of {} points for {} ({})", type, points, account.getEmail(), bookingReference);
        return transactionRepository.save(tx);
    }
}
