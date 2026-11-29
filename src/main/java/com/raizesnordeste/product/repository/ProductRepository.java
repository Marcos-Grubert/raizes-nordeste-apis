package com.raizesnordeste.product.repository;

import com.raizesnordeste.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    List<Product> findByAvailableTrue();

    List<Product> findByUnit_Id(Long unitId);

    List<Product> findByUnit_IdAndAvailableTrue(Long unitId);
}