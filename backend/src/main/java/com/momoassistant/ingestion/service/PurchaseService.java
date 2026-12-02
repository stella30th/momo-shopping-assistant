package com.momoassistant.ingestion.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.ingestion.dto.PurchaseDtos.LineResult;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseLineRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.inventory.service.InventoryService.PurchaseLine;
import com.momoassistant.inventory.service.InventoryService.RecordResult;
import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.service.TransactionService;

import lombok.RequiredArgsConstructor;

/**
 * Saves a confirmed purchase: one expense transaction per line, plus a cupboard item for consumables.
 * Shared by manual entry, receipt review and CSV import.
 */
@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final TransactionService transactions;
    private final InventoryService inventory;
    private final CategoryService categories;

    @Transactional
    public PurchaseResult save(long userId, PurchaseRequest req, TransactionSource source, Long receiptId) {
        List<LineResult> lines = new ArrayList<>();
        long total = 0;
        for (PurchaseLineRequest line : req.items()) {
            Category category = categories.getByCode(line.categoryCode());
            long amount = Math.multiplyExact(line.unitPrice(), line.quantity());
            total = Math.addExact(total, amount);
            // A free line (buy one get one, a gift) moves no money: no spending is recorded for it,
            // but it still goes to the cupboard when it is a consumable.
            Long txId = null;
            if (amount > 0) {
                Transaction tx = transactions.record(userId, TransactionType.EXPENSE, amount, req.purchasedOn(), category,
                        describe(line, req.merchant()), source, receiptId);
                txId = tx.getId();
            }

            if (!category.isConsumable()) {
                lines.add(new LineResult(line.name(), amount, txId, null, null, false, null, null, null, null, null));
                continue;
            }
            String unit = line.sizeUnit() == null ? null : line.sizeUnit().toLowerCase(Locale.ROOT);
            RecordResult r = inventory.recordPurchase(userId,
                    new PurchaseLine(line.name(), category, line.quantity(), line.unitPrice(), line.sizeValue(), unit,
                            line.expiryDate(), line.suggestedCycleDays()),
                    req.purchasedOn(), txId);
            lines.add(new LineResult(line.name(), amount, txId, r.item().getId(), r.product().getId(),
                    r.newProduct(), r.previousCycle(), r.product().getCycleDays(), r.product().getCycleSource(),
                    r.learning(), r.item().getPredictedRunoutOn()));
        }
        int transactionCount = (int) lines.stream().filter(l -> l.transactionId() != null).count();
        return new PurchaseResult(total, transactionCount, lines);
    }

    private static String describe(PurchaseLineRequest line, String merchant) {
        String base = line.quantity() > 1 ? line.name() + " x" + line.quantity() : line.name();
        return merchant == null || merchant.isBlank() ? base : base + " · " + merchant;
    }
}
