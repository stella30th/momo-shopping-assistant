package com.momoassistant.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.service.BillService;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.repository.TransactionRepository;
import com.momoassistant.transaction.service.TransactionService;
import com.momoassistant.user.domain.User;

class DemoDayGeneratorTest {

    private TransactionRepository stored;
    private TransactionService transactions;
    private BillService bills;
    private DemoDayGenerator generator;
    private User demo;

    @BeforeEach
    void setUp() {
        stored = mock(TransactionRepository.class);
        transactions = mock(TransactionService.class);
        bills = mock(BillService.class);
        CategoryService categories = mock(CategoryService.class);
        when(categories.getByCode(any())).thenReturn(mock(Category.class));
        generator = new DemoDayGenerator(stored, transactions, categories, bills);

        demo = new User("demo@momo.local", "x", "Linh");
        demo.setDemo(true);
        when(stored.findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescIdDesc(any(), any(), any())).thenReturn(List.of());
    }

    private RecurringBill gym(LocalDate settled) {
        RecurringBill b = mock(RecurringBill.class);
        Category health = mock(Category.class);
        when(health.getCode()).thenReturn("HEALTH");
        when(b.getId()).thenReturn(1L);
        when(b.getName()).thenReturn("Tập Gym");
        when(b.getCategory()).thenReturn(health);
        when(b.getAmount()).thenReturn(400_000L);
        when(b.getDayOfMonth()).thenReturn((short) 1);
        when(b.getLastSettledMonth()).thenReturn(settled);
        return b;
    }

    @Test
    void anAccountThatIsNotTheDemoOneIsNeverTouched() {
        User real = new User("a@b.c", "x", "Real");

        assertEquals(0, generator.generate(real, LocalDate.of(2026, 12, 3)));

        verifyNoInteractions(stored, transactions, bills);
    }

    @Test
    void recordsThePaymentAndMarksTheBillSettledForTheMonthTogether() {
        RecurringBill gym = gym(LocalDate.of(2026, 11, 1));
        when(bills.active(anyLong())).thenReturn(List.of(gym));
        demo = userWithId(demo);

        generator.generate(demo, LocalDate.of(2026, 12, 3));

        verify(transactions).record(anyLong(), eq(TransactionType.EXPENSE), eq(400_000L), eq(LocalDate.of(2026, 12, 1)),
                any(), eq("Thanh toán Tập Gym tháng 12/2026"), eq(TransactionSource.BILL), eq(null));
        verify(gym).setLastSettledMonth(LocalDate.of(2026, 12, 1));
    }

    @Test
    void aBillAlreadySettledForTheMonthIsLeftAlone() {
        RecurringBill gym = gym(LocalDate.of(2026, 12, 1));
        when(bills.active(anyLong())).thenReturn(List.of(gym));
        demo = userWithId(demo);

        generator.generate(demo, LocalDate.of(2026, 12, 3));

        verify(transactions, never()).record(anyLong(), any(), eq(400_000L), any(), any(), any(), eq(TransactionSource.BILL), any());
        verify(gym, never()).setLastSettledMonth(any());
    }

    /** BaseEntity has no setter for the id, and the generator needs one. */
    private static User userWithId(User u) {
        User spy = org.mockito.Mockito.spy(u);
        org.mockito.Mockito.doReturn(7L).when(spy).getId();
        return spy;
    }
}
