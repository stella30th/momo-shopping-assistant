package com.momoassistant.demo.persona;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.demo.persona.PersonaData.Purchase;

class PersonaDataTest {

    private static PersonaData data;

    @BeforeAll
    static void load() {
        data = PersonaData.load();
    }

    /** The statement and the shopping history describe the same payments once: balance must end where PERSONA_LINH.md says. */
    @Test
    void everyPaymentIsLoadedExactlyOnce() {
        long income = data.money().stream().filter(Money::income).mapToLong(Money::amount).sum();
        long everyday = data.money().stream().filter(m -> !m.income()).mapToLong(Money::amount).sum();
        long shopping = data.purchases().stream().filter(Purchase::inStatement)
                .mapToLong(p -> p.unitPrice() * p.quantity()).sum();

        assertEquals(1_850_000, data.openingBalance());
        assertEquals(24_190_000, data.openingBalance() + income - everyday - shopping);
    }

    @Test
    void statementAmountsComeFromBalanceChangesNotFromTheThousandsShorthand() {
        // "400" in the debit column of the gym fee means 400.000đ
        Money gym = data.money().stream().filter(m -> m.description().contains("CitiGym")).findFirst().orElseThrow();
        assertEquals(400_000, gym.amount());
        assertEquals(4, data.money().stream().filter(Money::income).count());
        assertTrue(data.money().stream().filter(Money::income).allMatch(m -> m.amount() == 15_000_000));
    }

    @Test
    void cupboardAndShoppingPaymentsComeFromTheShoppingHistoryOnly() {
        List<String> fromHistory = List.of("SKINCARE", "PERFUME", "SUPPLEMENT", "BEVERAGE", "HOUSEHOLD", "PERSONAL_CARE", "SHOPPING");
        assertTrue(data.money().stream().noneMatch(m -> fromHistory.contains(m.categoryCode())));
        assertEquals(31, data.purchases().size());
        assertEquals(30, data.purchases().stream().filter(Purchase::inStatement).count());
    }

    @Test
    void purchasesAreInDateOrderSoCyclesAreLearnedInTheRightSequence() {
        assertTrue(data.purchases().stream().map(Purchase::date).sorted().toList()
                .equals(data.purchases().stream().map(Purchase::date).toList()));
        assertTrue(data.money().stream().map(Money::date).sorted().toList()
                .equals(data.money().stream().map(Money::date).toList()));
    }

    @Test
    void theFirstPerfumeWasBoughtBeforeTheStatementAndMovedNoMoney() {
        Purchase first = data.purchases().getFirst();
        assertEquals("PERFUME", first.categoryCode());
        assertEquals(LocalDate.of(2026, 4, 18), first.date());
        assertFalse(first.inStatement());
        assertEquals(2_400_000, first.unitPrice());
    }

    @Test
    void productDetailsNeededByTheCycleAlgorithmsArePresent() {
        Purchase shampoo = data.purchases().stream()
                .filter(p -> p.name().startsWith("Dầu gội TRESemmé")).min(Comparator.comparing(Purchase::date)).orElseThrow();
        assertEquals(52, shampoo.suggestedCycleDays()); // "chu kỳ gợi ý" of the first purchase
        assertEquals("ml", shampoo.sizeUnit());
        assertEquals(0, shampoo.sizeValue().compareTo(new java.math.BigDecimal("650")));
        assertTrue(shampoo.consumable());
        assertTrue(data.purchases().stream().filter(Purchase::consumable).allMatch(p -> p.expiryDate() != null));
    }

    @Test
    void billsAndBudgets() {
        assertEquals(4, data.bills().size());
        assertEquals(4_650_000, data.bills().stream().mapToLong(PersonaData.Bill::amount).sum());
        assertEquals(20, data.budgets().size());
        assertTrue(data.budgets().stream().anyMatch(b -> b.categoryCode().equals("SNACK") && b.limit() == 800_000));
        assertTrue(data.budgets().stream().anyMatch(b -> b.categoryCode().equals("SHOPPING") && b.limit() == 1_500_000));
    }
}
