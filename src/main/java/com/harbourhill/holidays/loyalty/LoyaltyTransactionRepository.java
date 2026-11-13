package com.harbourhill.holidays.loyalty;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Long> {

    List<LoyaltyTransaction> findByAccountIdOrderByCreatedAtAscIdAsc(Long accountId);
}
