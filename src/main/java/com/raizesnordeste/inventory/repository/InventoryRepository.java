package com.raizesnordeste.inventory.repository;

import com.raizesnordeste.inventory.model.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    boolean existsByUnit_IdAndProduct_Id(Long unitId, Long productId);

    Optional<Inventory> findByUnit_IdAndProduct_Id(Long unitId, Long productId);

    List<Inventory> findByUnit_Id(Long unitId);
}