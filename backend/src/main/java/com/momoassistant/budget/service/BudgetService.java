package com.momoassistant.budget.service;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.budget.domain.Budget;
import com.momoassistant.budget.repository.BudgetRepository;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgets;
    private final CategoryService categories;
    private final TransactionRepository transactions;

    public record BudgetStatus(Budget budget, long spent) {
        public long remaining() {
            return budget.getLimitAmount() - spent;
        }
    }

    @Transactional(readOnly = true)
    public List<BudgetStatus> statuses(long userId, YearMonth month) {
        Map<Long, Long> spent = spentByCategory(userId, month);
        return budgets.findByUserIdAndMonth(userId, month.atDay(1)).stream()
                .map(b -> new BudgetStatus(b, spent.getOrDefault(b.getCategory().getId(), 0L)))
                .toList();
    }

    @Transactional
    public Budget upsert(long userId, YearMonth month, String categoryCode, long limit) {
        Category category = categories.getByCode(categoryCode);
        return budgets.findByUserIdAndCategoryIdAndMonth(userId, category.getId(), month.atDay(1))
                .map(b -> {
                    b.setLimitAmount(limit);
                    return b;
                })
                .orElseGet(() -> budgets.save(new Budget(userId, category, month.atDay(1), limit)));
    }

    @Transactional
    public void delete(long userId, long id) {
        budgets.delete(budgets.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ngân sách")));
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> spentByCategory(long userId, YearMonth month) {
        Map<Long, Long> result = new HashMap<>();
        for (Object[] row : transactions.sumExpenseByCategory(userId, month.atDay(1), month.atEndOfMonth())) {
            result.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return result;
    }
}
