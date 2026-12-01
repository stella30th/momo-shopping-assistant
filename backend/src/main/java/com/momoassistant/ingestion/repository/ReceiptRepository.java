package com.momoassistant.ingestion.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.ingestion.domain.Receipt;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    Optional<Receipt> findByIdAndUserId(Long id, Long userId);

    List<Receipt> findByUserIdAndStatusAndPurchasedOnAndTotalAmount(Long userId, Receipt.Status status,
            LocalDate purchasedOn, Long totalAmount);
}
