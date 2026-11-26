package com.momoassistant.ingestion.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.ingestion.service.PurchaseService;
import com.momoassistant.transaction.domain.TransactionSource;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/purchases")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseService purchases;

    /** Manual entry of a multi-item purchase. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResult create(@Valid @RequestBody PurchaseRequest req) {
        return purchases.save(CurrentUser.id(), req, TransactionSource.MANUAL, null);
    }
}
