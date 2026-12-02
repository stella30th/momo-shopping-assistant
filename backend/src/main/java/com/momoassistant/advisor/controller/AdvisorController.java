package com.momoassistant.advisor.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.advisor.dto.AdvisorDtos.CutSuggestionsDto;
import com.momoassistant.advisor.dto.AdvisorDtos.PurchaseCheckRequest;
import com.momoassistant.advisor.dto.AdvisorDtos.PurchaseCheckResponse;
import com.momoassistant.advisor.service.AdvisorService;
import com.momoassistant.common.security.CurrentUser;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdvisorController {

    private final AdvisorService advisor;

    /** Spec 6.8: duplicate / budget / upcoming bills / goal impact, plus short advice. Saves nothing. */
    @PostMapping("/purchase-check")
    public PurchaseCheckResponse check(@Valid @RequestBody PurchaseCheckRequest req) {
        return advisor.check(CurrentUser.id(), req);
    }

    /** Spec 6.7: where to spend less to reach the goal. */
    @GetMapping("/savings-goals/{id}/cut-suggestions")
    public CutSuggestionsDto cutSuggestions(@PathVariable long id) {
        return advisor.cutSuggestions(CurrentUser.id(), id);
    }
}
