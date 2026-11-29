package com.momoassistant.inventory.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.inventory.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByUserIdAndNormalizedName(Long userId, String normalizedName);

    @EntityGraph(attributePaths = "category")
    List<Product> findByUserIdOrderByNameAsc(Long userId);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndUserId(Long id, Long userId);
}
