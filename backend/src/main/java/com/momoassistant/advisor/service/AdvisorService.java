package com.momoassistant.advisor.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.advisor.domain.AdviceTemplates;
import com.momoassistant.advisor.domain.CutSuggester;
import com.momoassistant.advisor.domain.CutSuggester.CategorySpend;
import com.momoassistant.advisor.domain.CutSuggester.Stock;
import com.momoassistant.advisor.domain.PurchaseChecker;
import com.momoassistant.advisor.domain.PurchaseChecker.Facts;
import com.momoassistant.advisor.domain.PurchaseChecker.GoalMonth;
import com.momoassistant.advisor.domain.PurchaseChecker.StockFact;
import com.momoassistant.advisor.dto.AdvisorDtos.CutSuggestionsDto;
import com.momoassistant.advisor.dto.AdvisorDtos.MonthExplanationDto;
import com.momoassistant.advisor.dto.AdvisorDtos.PurchaseCheckRequest;
import com.momoassistant.advisor.dto.AdvisorDtos.PurchaseCheckResponse;
import com.momoassistant.advisor.dto.AdvisorDtos.SuggestionDto;
import com.momoassistant.ai.AdviceWriter;
import com.momoassistant.bill.service.BillService;
import com.momoassistant.budget.service.BudgetService;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.NameNormalizer;
import com.momoassistant.inventory.dto.InventoryDtos.ItemDto;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.savings.domain.SavingsGoal;
import com.momoassistant.savings.dto.SavingsDtos.GoalDto;
import com.momoassistant.savings.dto.SavingsDtos.MonthDto;
import com.momoassistant.savings.dto.SavingsDtos.PlanDto;
import com.momoassistant.savings.service.SavingsPlanService;
import com.momoassistant.transaction.service.TransactionService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

/** Pre-purchase check (spec 6.8) and cut suggestions (spec 6.7): numbers from rules, wording from AI. */
@Service
@RequiredArgsConstructor
public class AdvisorService {

    private static final int HISTORY_MONTHS = 3;
    private static final String DEFAULT_CATEGORY = "OTHER";

    private final InventoryService inventory;
    private final BudgetService budgets;
    private final BillService bills;
    private final CategoryService categories;
    private final TransactionService transactions;
    private final SavingsPlanService savings;
    private final AppClock clock;
    private final AdviceWriter writer;
    private final JsonMapper json;

    // ---------------------------------------------------------------- 6.8

    @Transactional(readOnly = true)
    public PurchaseCheckResponse check(long userId, PurchaseCheckRequest req) {
        LocalDate today = clock.today(userId);
        YearMonth month = YearMonth.from(today);
        String name = req.name().trim();
        long price = req.price();

        InventoryItem match = findSimilar(userId, name, req.categoryCode());
        Category category = resolveCategory(req.categoryCode(), match);

        StockFact stock = null;
        if (match != null) {
            ItemDto dto = ItemDto.of(match, today);
            stock = new StockFact(match.getProduct().getId(), match.getProduct().getName(), dto.percentLeft(),
                    dto.daysLeft(), match.getPredictedRunoutOn());
        }

        Long limit = null;
        long spent = budgets.spentByCategory(userId, month).getOrDefault(category.getId(), 0L);
        for (var s : budgets.statuses(userId, month)) {
            if (s.budget().getCategory().getId().equals(category.getId())) {
                limit = s.budget().getLimitAmount();
            }
        }

        long billsDue = bills.active(userId).stream()
                .filter(b -> !BillService.nextDue(b, today).isAfter(today.plusDays(PurchaseChecker.BILL_WINDOW_DAYS)))
                .mapToLong(b -> b.getAmount()).sum();

        Facts facts = PurchaseChecker.check(new PurchaseChecker.Input(name, price, stock, limit, spent,
                transactions.balance(userId, today), billsDue, goalMonth(userId, month)));

        String factsJson = json.writeValueAsString(facts);
        Optional<String> ai = writer.write("Tư vấn cho người dùng có nên mua \"" + name
                + "\" ngay bây giờ không, dựa trên các kiểm tra trong FACTS (trùng đồ, ngân sách, khoản sắp trả, mục tiêu tiết kiệm). Nếu mọi kiểm tra đều ổn, nói ngắn gọn là có thể mua.",
                factsJson);
        return new PurchaseCheckResponse(category.getCode(), category.getName(), facts,
                ai.orElseGet(() -> AdviceTemplates.purchase(facts)), ai.isPresent());
    }

    /** Same product, or a similar name in the same category (when the user gave one), still in the cupboard. */
    private InventoryItem findSimilar(long userId, String name, String categoryCode) {
        String normalized = NameNormalizer.normalize(name);
        InventoryItem best = null;
        for (InventoryItem i : inventory.activeItems(userId)) {
            var p = i.getProduct();
            boolean sameCategory = categoryCode == null || categoryCode.isBlank()
                    || p.getCategory().getCode().equals(categoryCode);
            boolean exact = p.getNormalizedName().equals(normalized);
            boolean matches = exact || (sameCategory && PurchaseChecker.similar(p.getNormalizedName(), normalized));
            if (matches && (best == null || i.getPredictedRunoutOn().isAfter(best.getPredictedRunoutOn()))) {
                best = i;
            }
        }
        return best;
    }

    private Category resolveCategory(String code, InventoryItem match) {
        if (code != null && !code.isBlank()) {
            return categories.getByCode(code);
        }
        return match != null ? match.getProduct().getCategory() : categories.getByCode(DEFAULT_CATEGORY);
    }

    /** The first active goal that covers this month, with that month's planned saving and breathing room. */
    private GoalMonth goalMonth(long userId, YearMonth month) {
        for (GoalDto g : savings.list(userId)) {
            if (g.status() != SavingsGoal.Status.ACTIVE) {
                continue;
            }
            PlanDto plan = savings.plan(userId, g.id(), null);
            for (MonthDto m : plan.months()) {
                if (YearMonth.from(m.month()).equals(month)) {
                    return new GoalMonth(g.name(), m.planned(), Math.max(0, m.capacity() - m.planned()));
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- plan month explanation (spec S5, §7)

    /**
     * Why a month of the current plan saves more or less. The amounts come from the plan; the AI only words them,
     * and an answer with a number that is not in these facts is dropped.
     */
    @Transactional(readOnly = true)
    public MonthExplanationDto explainMonth(long userId, long goalId, YearMonth month) {
        PlanDto plan = savings.plan(userId, goalId, null);
        MonthDto row = plan.months().stream().filter(m -> YearMonth.from(m.month()).equals(month)).findFirst()
                .orElseThrow(() -> new NotFoundException("Tháng này không nằm trong kế hoạch"));
        if (row.actual() != null) {
            return new MonthExplanationDto(null); // closed month: the page states the result itself
        }
        long open = plan.months().stream().filter(m -> m.actual() == null).count();
        long averageReorder = plan.months().stream().filter(m -> m.actual() == null).mapToLong(MonthDto::reorderFc).sum()
                / Math.max(1, open);

        // The conclusion is decided here, so the AI cannot get the direction wrong (a light month saves MORE).
        String type = row.reorderFc() > averageReorder * 13 / 10 ? "HEAVY_MONTH_SAVES_LESS"
                : row.reorderFc() < averageReorder * 7 / 10 ? "LIGHT_MONTH_SAVES_MORE" : "NORMAL_MONTH";
        long averagePlanned = plan.months().stream().filter(m -> m.actual() == null).mapToLong(MonthDto::planned).sum()
                / Math.max(1, open);

        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("month", month.getMonthValue() + "/" + month.getYear());
        facts.put("goal", plan.goal().name());
        facts.put("monthType", type);
        facts.put("averagePlannedSavingOfOtherMonths", averagePlanned);
        facts.put("plannedSaving", row.planned());
        facts.put("reorderCost", row.reorderFc());
        facts.put("averageReorderCostOfOtherMonths", averageReorder);
        facts.put("capacity", row.capacity());
        facts.put("roomLeftAfterSaving", Math.max(0, row.capacity() - row.planned()));
        facts.put("itemsToRebuy", row.reorderItems().stream()
                .sorted(Comparator.comparingLong(i -> -i.price())).limit(4)
                .map(i -> Map.of("name", i.name(), "price", i.price())).toList());
        return new MonthExplanationDto(writer.write(
                "Giải thích kế hoạch tiết kiệm của tháng này theo monthType: HEAVY_MONTH_SAVES_LESS nghĩa là tháng nhiều đồ "
                        + "cần mua lại nên để dành ÍT hơn các tháng khác; LIGHT_MONTH_SAVES_MORE nghĩa là tháng ít đồ cần mua lại "
                        + "nên để dành NHIỀU hơn; NORMAL_MONTH là mức bình thường. Không in nguyên văn các mã monthType, hãy diễn đạt bằng lời. Nêu tên các món chính phải mua lại và nói "
                        + "tháng nào cũng còn lại cùng một khoản dư (roomLeftAfterSaving).",
                json.writeValueAsString(facts)).orElse(null));
    }

    // ---------------------------------------------------------------- 6.7

    @Transactional(readOnly = true)
    public CutSuggestionsDto cutSuggestions(long userId, long goalId) {
        LocalDate today = clock.today(userId);
        PlanDto plan = savings.plan(userId, goalId, null);
        GoalDto goal = plan.goal();

        YearMonth first = YearMonth.from(goal.startMonth());
        YearMonth last = first.plusMonths(goal.months() - 1L);
        YearMonth from = YearMonth.from(today).isAfter(first) ? YearMonth.from(today) : first;
        int monthsLeft = (int) Math.max(1, from.until(last, ChronoUnit.MONTHS) + 1);
        LocalDate periodStart = today.isAfter(from.atDay(1)) ? today : from.atDay(1);
        int periodDays = (int) Math.max(1, ChronoUnit.DAYS.between(periodStart, last.atEndOfMonth()) + 1);

        var suggestions = CutSuggester.suggest(recentSpending(userId, YearMonth.from(today)), stock(userId),
                periodDays, monthsLeft);
        long total = suggestions.stream().mapToLong(CutSuggester.Suggestion::periodSave).sum();
        List<SuggestionDto> items = suggestions.stream().map(s -> new SuggestionDto(s.kind(), s.refId(), s.label(),
                s.elasticity(), s.current(), s.monthlySave(), s.periodSave(), s.percent(),
                AdviceTemplates.suggestion(s))).toList();

        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("goal", goal.name());
        facts.put("monthsLeft", monthsLeft);
        facts.put("totalPeriodSave", total);
        facts.put("suggestions", items);
        Optional<String> ai = items.isEmpty() ? Optional.empty() : writer.write(
                "Tóm tắt các gợi ý cắt giảm để người dùng đạt mục tiêu \"" + goal.name()
                        + "\": nêu gợi ý đáng làm nhất và tổng số tiền có thể để dành thêm.",
                json.writeValueAsString(facts));
        return new CutSuggestionsDto(goal.name(), monthsLeft, total, items,
                ai.orElseGet(() -> AdviceTemplates.cutSummary(suggestions, total)), ai.isPresent());
    }

    /** Average monthly spending per everyday (non-cupboard) category over the last complete months. */
    private List<CategorySpend> recentSpending(long userId, YearMonth current) {
        Map<Long, Category> byId = new HashMap<>();
        categories.list().forEach(c -> byId.put(c.getId(), c));
        Map<Long, Long> totals = new HashMap<>();
        int monthsWithData = 0;
        for (int k = 1; k <= HISTORY_MONTHS; k++) {
            Map<Long, Long> spent = budgets.spentByCategory(userId, current.minusMonths(k));
            if (spent.values().stream().mapToLong(Long::longValue).sum() > 0) {
                monthsWithData++;
            }
            spent.forEach((id, amount) -> totals.merge(id, amount, Long::sum));
        }
        if (monthsWithData == 0) {
            // New user: only this month's data exists.
            budgets.spentByCategory(userId, current).forEach(totals::put);
            monthsWithData = 1;
        }
        int divisor = monthsWithData;
        List<CategorySpend> result = new ArrayList<>();
        totals.forEach((id, total) -> {
            Category c = byId.get(id);
            if (c != null && !c.isConsumable()) {
                result.add(new CategorySpend(c.getCode(), c.getName(), c.getElasticity(), total / divisor));
            }
        });
        result.sort(Comparator.comparing(CategorySpend::code));
        return result;
    }

    /** One entry per cupboard product, at the last price paid. */
    private List<Stock> stock(long userId) {
        Map<Long, Stock> byProduct = new LinkedHashMap<>();
        for (InventoryItem i : inventory.activeItems(userId)) {
            var p = i.getProduct();
            long price = p.getLastUnitPrice() != null ? p.getLastUnitPrice() : i.getUnitPrice();
            byProduct.putIfAbsent(p.getId(), new Stock(p.getId(), p.getName(), p.getCategory().getElasticity(),
                    p.getCycleDays(), price));
        }
        return List.copyOf(byProduct.values());
    }
}
