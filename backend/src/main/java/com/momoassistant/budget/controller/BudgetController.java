package com.momoassistant.budget.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.budget.service.BudgetService.BudgetStatus;
import com.momoassistant.budget.service.BudgetService;
import com.momoassistant.common.money.Vnd;
import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.time.Months;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgets;
    private final AppClock clock;

    public record BudgetRequest(String month, @NotBlank String categoryCode, @PositiveOrZero(message = Vnd.MSG_NOT_NEGATIVE) @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) long limitAmount) {}

    public record BudgetDto(long id, String month, String categoryCode, String categoryName, long limitAmount,
            long spent, long remaining) {

        static BudgetDto of(BudgetStatus s) {
            var b = s.budget();
            return new BudgetDto(b.getId(), b.getMonth().toString().substring(0, 7), b.getCategory().getCode(),
                    b.getCategory().getName(), b.getLimitAmount(), s.spent(), s.remaining());
        }
    }

    @GetMapping
    public List<BudgetDto> list(@RequestParam(required = false) String month) {
        long userId = CurrentUser.id();
        return budgets.statuses(userId, Months.parseOr(month, clock.today(userId))).stream()
                .map(BudgetDto::of).toList();
    }

    @PutMapping
    public List<BudgetDto> upsert(@Valid @RequestBody BudgetRequest req) {
        long userId = CurrentUser.id();
        var month = Months.parseOr(req.month(), clock.today(userId));
        budgets.upsert(userId, month, req.categoryCode(), req.limitAmount());
        return budgets.statuses(userId, month).stream().map(BudgetDto::of).toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        budgets.delete(CurrentUser.id(), id);
    }
}
