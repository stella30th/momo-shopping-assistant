package com.momoassistant.transaction.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionType;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @EntityGraph(attributePaths = "category")
    List<Transaction> findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescIdDesc(Long userId, LocalDate from, LocalDate to);

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndOccurredOnAndTypeAndAmountAndDescription(Long userId, LocalDate occurredOn,
            TransactionType type, long amount, String description);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = :type and t.occurredOn between :from and :to
            """)
    long sumAmount(Long userId, TransactionType type, LocalDate from, LocalDate to);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = :type and t.occurredOn <= :until
            """)
    long sumAmountUntil(Long userId, TransactionType type, LocalDate until);

    /** Expense per category in a period: rows of [categoryId, sum]. */
    @Query("""
            select t.category.id, sum(t.amount) from Transaction t
            where t.userId = :userId and t.type = com.momoassistant.transaction.domain.TransactionType.EXPENSE
              and t.occurredOn between :from and :to
            group by t.category.id
            """)
    List<Object[]> sumExpenseByCategory(Long userId, LocalDate from, LocalDate to);
}
