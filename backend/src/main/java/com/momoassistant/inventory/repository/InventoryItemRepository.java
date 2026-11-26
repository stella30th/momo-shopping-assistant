package com.momoassistant.inventory.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.ItemStatus;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    @EntityGraph(attributePaths = {"product", "product.category"})
    List<InventoryItem> findByUserIdAndStatusOrderByPredictedRunoutOnAsc(Long userId, ItemStatus status);

    List<InventoryItem> findByProductIdAndStatusOrderByPurchasedOnAsc(Long productId, ItemStatus status);

    @EntityGraph(attributePaths = {"product", "product.category"})
    List<InventoryItem> findByProductIdOrderByPurchasedOnDesc(Long productId);

    @EntityGraph(attributePaths = {"product", "product.category"})
    Optional<InventoryItem> findByIdAndUserId(Long id, Long userId);
}
