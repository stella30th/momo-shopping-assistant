package com.momoassistant.bill.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.bill.domain.RecurringBill;

public interface RecurringBillRepository extends JpaRepository<RecurringBill, Long> {

    @EntityGraph(attributePaths = "category")
    List<RecurringBill> findByUserIdOrderByDayOfMonthAsc(Long userId);

    @EntityGraph(attributePaths = "category")
    List<RecurringBill> findByUserIdAndActiveTrue(Long userId);

    Optional<RecurringBill> findByIdAndUserId(Long id, Long userId);
}
