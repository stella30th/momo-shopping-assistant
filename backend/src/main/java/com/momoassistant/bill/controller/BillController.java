package com.momoassistant.bill.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.dto.BillDtos.BillDto;
import com.momoassistant.bill.dto.BillDtos.BillRequest;
import com.momoassistant.bill.service.BillService;
import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/recurring-bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService bills;
    private final AppClock clock;

    @GetMapping
    public List<BillDto> list() {
        long userId = CurrentUser.id();
        LocalDate today = clock.today(userId);
        return bills.list(userId).stream().map(b -> dto(b, today)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BillDto create(@Valid @RequestBody BillRequest req) {
        long userId = CurrentUser.id();
        return dto(bills.create(userId, req), clock.today(userId));
    }

    @PutMapping("/{id}")
    public BillDto update(@PathVariable long id, @Valid @RequestBody BillRequest req) {
        long userId = CurrentUser.id();
        return dto(bills.update(userId, id, req), clock.today(userId));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        bills.delete(CurrentUser.id(), id);
    }

    private static BillDto dto(RecurringBill b, LocalDate today) {
        return BillDto.of(b, BillService.nextDue(b, today));
    }
}
