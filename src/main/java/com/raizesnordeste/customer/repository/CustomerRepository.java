package com.raizesnordeste.customer.repository;

import com.raizesnordeste.customer.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailAddress(String emailAddress);

    Optional<Customer> findByEmailAddress(String emailAddress);
}