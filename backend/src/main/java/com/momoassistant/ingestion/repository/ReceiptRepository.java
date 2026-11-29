package com.momoassistant.ingestion.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.ingestion.domain.Receipt;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    Optional<Receipt> findByIdAndUserId(Long id, Long userId);
}
