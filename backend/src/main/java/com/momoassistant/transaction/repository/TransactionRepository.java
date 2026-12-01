package com.momoassistant.transaction.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @EntityGraph(attributePaths = "category")
    List<Transaction> findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescIdDesc(Long userId, LocalDate from, LocalDate to);

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndOccurredOnAndTypeAndAmountAndDescription(Long userId, LocalDate occurredOn,
            TransactionType type, long amount, String description);

    /** Statement rows of a given source whose amount and date are close to a payment (receipt ↔ CSV matching). */
    @Query("""
            select t from Transaction t
            where t.userId = :userId and t.source = :source
              and t.type = com.momoassistant.transaction.domain.TransactionType.EXPENSE
              and t.amount between :minAmount and :maxAmount and t.occurredOn between :from and :to
            """)
    List<Transaction> findPaymentCandidates(Long userId, TransactionSource source, long minAmount, long maxAmount,
            LocalDate from, LocalDate to);

    /** Spending saved from each receipt in a period: rows of [receiptId, sum, purchase date]. */
    @Query("""
            select t.receiptId, sum(t.amount), max(t.occurredOn) from Transaction t
            where t.userId = :userId and t.receiptId is not null
              and t.source = com.momoassistant.transaction.domain.TransactionSource.RECEIPT
              and t.type = com.momoassistant.transaction.domain.TransactionType.EXPENSE
              and t.occurredOn between :from and :to
            group by t.receiptId
            """)
    List<Object[]> receiptTotals(Long userId, LocalDate from, LocalDate to);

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

    /**
     * Day-to-day spending in a period (spec 6.5 living_fc): expenses that are neither a recurring bill nor a
     * cupboard purchase, since those two are forecast separately.
     */
    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = com.momoassistant.transaction.domain.TransactionType.EXPENSE
              and t.occurredOn between :from and :to
              and t.source <> com.momoassistant.transaction.domain.TransactionSource.BILL
              and not exists (select 1 from InventoryItem i where i.transactionId = t.id)
            """)
    long sumLivingExpense(Long userId, LocalDate from, LocalDate to);

    @Query("select min(t.occurredOn) from Transaction t where t.userId = :userId")
    Optional<LocalDate> firstTransactionDate(Long userId);

    /** Expense per category in a period: rows of [categoryId, sum]. */
    @Query("""
            select t.category.id, sum(t.amount) from Transaction t
            where t.userId = :userId and t.type = com.momoassistant.transaction.domain.TransactionType.EXPENSE
              and t.occurredOn between :from and :to
            group by t.category.id
            """)
    List<Object[]> sumExpenseByCategory(Long userId, LocalDate from, LocalDate to);
}
