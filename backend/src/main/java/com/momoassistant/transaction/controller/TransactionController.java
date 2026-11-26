package com.momoassistant.transaction.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.time.Months;
import com.momoassistant.transaction.dto.TransactionDtos.CreateTransactionRequest;
import com.momoassistant.transaction.dto.TransactionDtos.MonthSummary;
import com.momoassistant.transaction.dto.TransactionDtos.TransactionDto;
import com.momoassistant.transaction.service.TransactionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactions;
    private final AppClock clock;

    @GetMapping
    public List<TransactionDto> list(@RequestParam(required = false) String month,
            @RequestParam(required = false) String category) {
        long userId = CurrentUser.id();
        return transactions.list(userId, Months.parseOr(month, clock.today(userId)), category).stream()
                .map(TransactionDto::of).toList();
    }

    @GetMapping("/summary")
    public MonthSummary summary(@RequestParam(required = false) String month) {
        long userId = CurrentUser.id();
        return transactions.summary(userId, Months.parseOr(month, clock.today(userId)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionDto create(@Valid @RequestBody CreateTransactionRequest req) {
        return TransactionDto.of(transactions.create(CurrentUser.id(), req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        transactions.delete(CurrentUser.id(), id);
    }
}
