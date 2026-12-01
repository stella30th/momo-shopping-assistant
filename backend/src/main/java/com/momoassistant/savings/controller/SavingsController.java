package com.momoassistant.savings.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.savings.dto.SavingsDtos.CreateGoalRequest;
import com.momoassistant.savings.dto.SavingsDtos.GoalDto;
import com.momoassistant.savings.dto.SavingsDtos.PlanDto;
import com.momoassistant.savings.service.SavingsPlanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/savings-goals")
@RequiredArgsConstructor
public class SavingsController {

    private final SavingsPlanService savings;

    @GetMapping
    public List<GoalDto> list() {
        return savings.list(CurrentUser.id());
    }

    /** What the plan would look like, without saving (used while the user types the goal). */
    @PostMapping("/preview")
    public PlanDto preview(@Valid @RequestBody CreateGoalRequest req) {
        return savings.preview(CurrentUser.id(), req);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanDto create(@Valid @RequestBody CreateGoalRequest req) {
        return savings.create(CurrentUser.id(), req);
    }

    @GetMapping("/{id}/plan")
    public PlanDto plan(@PathVariable long id, @RequestParam(required = false) Integer version) {
        return savings.plan(CurrentUser.id(), id, version);
    }

    @PostMapping("/{id}/rebalance")
    public PlanDto rebalance(@PathVariable long id) {
        return savings.rebalance(CurrentUser.id(), id);
    }
}
