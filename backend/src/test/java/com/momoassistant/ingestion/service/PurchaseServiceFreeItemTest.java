package com.momoassistant.ingestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseLineRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.inventory.service.InventoryService.PurchaseLine;
import com.momoassistant.inventory.service.InventoryService.RecordResult;
import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.service.TransactionService;

/** Buy-one-get-one receipts print the gift line at 0đ: it must be accepted, not dropped and not counted as spending. */
class PurchaseServiceFreeItemTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 21);

    private TransactionService transactions;
    private InventoryService inventory;
    private PurchaseService purchases;
    private Category consumable;

    @BeforeEach
    void setUp() {
        transactions = mock(TransactionService.class);
        inventory = mock(InventoryService.class);
        CategoryService categories = mock(CategoryService.class);
        consumable = mock(Category.class);
        when(consumable.isConsumable()).thenReturn(true);
        Category plain = mock(Category.class);
        when(plain.isConsumable()).thenReturn(false);
        when(categories.getByCode("HEALTH_SUPPLY")).thenReturn(consumable);
        when(categories.getByCode("SHOPPING")).thenReturn(plain);

        Transaction paid = mock(Transaction.class);
        when(paid.getId()).thenReturn(55L);
        when(transactions.record(anyLong(), any(), anyLong(), any(), any(), any(), any(), any())).thenReturn(paid);

        Product product = new Product(1L, consumable, "Khẩu trang", null, null, 30);
        InventoryItem item = InventoryItem.builder().userId(1L).product(product).purchasedOn(DAY).quantity(1)
                .unitPrice(0).predictedRunoutOn(DAY.plusDays(30)).build();
        when(inventory.recordPurchase(anyLong(), any(PurchaseLine.class), any(), any()))
                .thenReturn(new RecordResult(item, product, true, null, 30));
        purchases = new PurchaseService(transactions, inventory, categories);
    }

    private static PurchaseRequest request(PurchaseLineRequest... lines) {
        return new PurchaseRequest(DAY, "Pharmacity", List.of(lines));
    }

    private static PurchaseLineRequest line(String category, long price) {
        return new PurchaseLineRequest("Khẩu trang y tế", category, 1, price, null, null, null, null);
    }

    @Test
    void freeConsumableLineGoesToTheCupboardWithoutASpendingRecord() {
        PurchaseResult r = purchases.save(1L, request(line("HEALTH_SUPPLY", 0)), TransactionSource.RECEIPT, null);

        verify(transactions, never()).record(anyLong(), any(), anyLong(), any(), any(), any(), any(), any());
        ArgumentCaptor<PurchaseLine> sent = ArgumentCaptor.forClass(PurchaseLine.class);
        verify(inventory).recordPurchase(eq(1L), sent.capture(), eq(DAY), eq(null));
        assertEquals(0, sent.getValue().unitPrice());
        assertEquals(1, r.lines().size());
        assertNull(r.lines().getFirst().transactionId());
        assertEquals(0, r.transactionCount());
        assertEquals(0, r.totalAmount());
    }

    @Test
    void buyOneGetOneRecordsOnlyThePaidUnit() {
        PurchaseResult r = purchases.save(1L,
                request(line("HEALTH_SUPPLY", 0), line("HEALTH_SUPPLY", 69_000)), TransactionSource.RECEIPT, null);

        verify(transactions).record(eq(1L), any(), eq(69_000L), eq(DAY), eq(consumable), any(), eq(TransactionSource.RECEIPT), any());
        assertEquals(2, r.lines().size());
        assertEquals(1, r.transactionCount());
        assertEquals(69_000, r.totalAmount());
        assertEquals(55L, r.lines().get(1).transactionId());
    }

    @Test
    void freeLineOfANonConsumableCategoryRecordsNothingButIsReported() {
        PurchaseResult r = purchases.save(1L, request(line("SHOPPING", 0)), TransactionSource.MANUAL, null);

        verify(transactions, never()).record(anyLong(), any(), anyLong(), any(), any(), any(), any(), any());
        verify(inventory, never()).recordPurchase(anyLong(), any(PurchaseLine.class), any(), any());
        assertEquals(1, r.lines().size());
        assertNull(r.lines().getFirst().transactionId());
    }
}
