package com.momoassistant.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.category.domain.Category;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.repository.InventoryItemRepository;
import com.momoassistant.inventory.repository.ProductRepository;
import com.momoassistant.inventory.service.InventoryService.PurchaseLine;

/** A free gift unit joins the cupboard but must not become "the price of this product". */
class InventoryServiceFreeItemTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 21);

    private ProductRepository products;
    private InventoryItemRepository items;
    private InventoryService inventory;
    private Category category;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        items = mock(InventoryItemRepository.class);
        inventory = new InventoryService(products, items);
        category = mock(Category.class);
        when(category.getDefaultDaysPerUnit()).thenReturn(30);
        when(products.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(items.save(any(InventoryItem.class))).thenAnswer(i -> i.getArgument(0));
        when(items.findByProductIdAndStatusOrderByPurchasedOnAsc(any(), any())).thenReturn(List.of());
    }

    private PurchaseLine line(long price) {
        return new PurchaseLine("Khẩu trang y tế", category, 1, price, null, null, null, null);
    }

    @Test
    void firstPurchaseThatIsFreeLeavesNoLastPrice() {
        when(products.findByUserIdAndNormalizedName(1L, "khau trang y te")).thenReturn(Optional.empty());

        var r = inventory.recordPurchase(1L, line(0), DAY, null);

        assertNull(r.product().getLastUnitPrice());
        assertEquals(0, r.item().getUnitPrice());
        assertEquals(DAY.plusDays(30), r.item().getPredictedRunoutOn());
    }

    @Test
    void aFreeUnitDoesNotOverwriteThePriceLastPaid() {
        Product existing = new Product(1L, category, "Khẩu trang y tế", null, null, 30);
        existing.setLastUnitPrice(69_000L);
        when(products.findByUserIdAndNormalizedName(1L, "khau trang y te")).thenReturn(Optional.of(existing));

        inventory.recordPurchase(1L, line(0), DAY, null);

        assertEquals(69_000L, existing.getLastUnitPrice());
    }

    @Test
    void aPaidPurchaseUpdatesThePriceLastPaid() {
        Product existing = new Product(1L, category, "Khẩu trang y tế", null, null, 30);
        existing.setLastUnitPrice(69_000L);
        when(products.findByUserIdAndNormalizedName(1L, "khau trang y te")).thenReturn(Optional.of(existing));

        inventory.recordPurchase(1L, line(75_000), DAY, null);

        assertEquals(75_000L, existing.getLastUnitPrice());
    }
}
