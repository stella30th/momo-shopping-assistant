package com.momoassistant.advisor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.momoassistant.advisor.domain.CutSuggester.CategorySpend;
import com.momoassistant.advisor.domain.CutSuggester.Kind;
import com.momoassistant.advisor.domain.CutSuggester.Stock;
import com.momoassistant.category.domain.Elasticity;

class CutSuggesterTest {

    @Test
    void essentialSpendingIsNeverSuggested() {
        var r = CutSuggester.suggest(List.of(new CategorySpend("HOUSING", "Nhà ở", Elasticity.ESSENTIAL, 3_500_000)),
                List.of(new Stock(1, "Dầu gội", Elasticity.ESSENTIAL, 50, 100_000)), 180, 6);
        assertTrue(r.isEmpty());
    }

    @Test
    void categoryCutIs20PercentOfAverageOverTheMonthsLeft() {
        var r = CutSuggester.suggest(List.of(new CategorySpend("SNACK", "Đồ ăn vặt", Elasticity.DISCRETIONARY, 800_000)),
                List.of(), 180, 6);
        assertEquals(1, r.size());
        assertEquals(Kind.CATEGORY_CUT, r.getFirst().kind());
        assertEquals(160_000, r.getFirst().monthlySave());
        assertEquals(960_000, r.getFirst().periodSave());
    }

    @Test
    void stretchingTheCycleSavesWholePurchases() {
        // perfume: 150-day cycle, 180 days left → 1 purchase, at 180 days still 1 → no saving
        // vitamin: 60-day cycle → 3 purchases, at 72 days → 2 → saves 1
        var r = CutSuggester.suggest(List.of(), List.of(
                new Stock(1, "Nước hoa", Elasticity.DISCRETIONARY, 150, 2_400_000),
                new Stock(2, "Vitamin", Elasticity.FLEXIBLE, 60, 350_000)), 180, 6);
        assertEquals(1, r.size());
        assertEquals("Vitamin", r.getFirst().label());
        assertEquals(350_000, r.getFirst().periodSave());
    }

    @Test
    void discretionaryComesBeforeFlexibleThenBiggestSaving() {
        var r = CutSuggester.suggest(List.of(
                new CategorySpend("TRANSPORT", "Đi lại", Elasticity.FLEXIBLE, 2_000_000),
                new CategorySpend("SHOPPING", "Mua sắm", Elasticity.DISCRETIONARY, 500_000),
                new CategorySpend("ENTERTAINMENT", "Giải trí", Elasticity.DISCRETIONARY, 900_000)), List.of(), 90, 3);
        assertEquals(List.of("ENTERTAINMENT", "SHOPPING", "TRANSPORT"),
                r.stream().map(CutSuggester.Suggestion::code).toList());
    }

    @Test
    void neverMoreThanSixSuggestions() {
        var spend = IntStream.range(0, 10)
                .mapToObj(i -> new CategorySpend("C" + i, "Cat " + i, Elasticity.FLEXIBLE, 100_000L * (i + 1))).toList();
        assertEquals(CutSuggester.MAX_SUGGESTIONS, CutSuggester.suggest(spend, List.of(), 90, 3).size());
    }
}
