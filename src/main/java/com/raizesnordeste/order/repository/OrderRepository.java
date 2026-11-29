package com.raizesnordeste.order.repository;

import com.raizesnordeste.order.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerUser_IdOrderByCreatedAtDesc(Long customerUserId);

    List<Order> findAllByOrderByCreatedAtDesc();
}