package com.momoassistant.ingestion.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.ingestion.dto.ReceiptDtos.ReceiptDraft;
import com.momoassistant.ingestion.service.ReceiptService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receipts;

    /**
     * Uploads one receipt (one photo, or several photos of one long receipt, top first) and returns an AI draft
     * for the review screen. Nothing is spent yet.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReceiptDraft upload(@RequestPart("file") List<MultipartFile> files) {
        return receipts.upload(CurrentUser.id(), files);
    }

    /**
     * Saves the reviewed lines as spending + cupboard items.
     * {@code replaceTransactionId}: statement row (CSV) of this same payment, removed to avoid counting it twice.
     */
    @PostMapping("/{id}/confirm")
    public PurchaseResult confirm(@PathVariable long id, @Valid @RequestBody PurchaseRequest req,
            @RequestParam(required = false) Long replaceTransactionId) {
        return receipts.confirm(CurrentUser.id(), id, req, replaceTransactionId);
    }
}
