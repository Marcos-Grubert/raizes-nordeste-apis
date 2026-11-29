package com.raizesnordeste.loyalty.repository;

import com.raizesnordeste.loyalty.model.LoyaltyAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoyaltyAccountRepository extends JpaRepository<LoyaltyAccount, Long> {

    boolean existsByUser_Id(Long userId);

    Optional<LoyaltyAccount> findByUser_Id(Long userId);
}