package com.momoassistant.demo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.bill.dto.BillDtos.BillRequest;
import com.momoassistant.bill.service.BillService;
import com.momoassistant.budget.service.BudgetService;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.demo.TimeTravelService.Result;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.demo.persona.PersonaData.Purchase;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseLineRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.service.PurchaseService;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.inventory.service.InventoryService.PurchaseLine;
import com.momoassistant.savings.dto.SavingsDtos.CreateGoalRequest;
import com.momoassistant.savings.service.SavingsPlanService;
import com.momoassistant.scheduler.DailyJobService;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.service.TransactionService;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Loads the sample persona (Linh) into the demo account through the same services a real user goes through.
 * Only the inputs come from the CSV files: purchases, statement rows, bills and budgets. Cycles, run-out dates,
 * notifications and the savings plan are produced by the real algorithms, never copied from the files.
 */
@Service
@RequiredArgsConstructor
public class DemoDataSeeder {

    public static final String GOAL_NAME = "Quỹ dự phòng & chuyến đi Nhật Bản";
    public static final long GOAL_AMOUNT = 30_000_000L;
    public static final int GOAL_MONTHS = 6;
    public static final LocalDate GOAL_START = LocalDate.of(2026, 12, 1);

    private final JdbcTemplate jdbc;
    private final EntityManager em;
    private final UserRepository users;
    private final CategoryService categories;
    private final BillService bills;
    private final BudgetService budgets;
    private final TransactionService transactions;
    private final PurchaseService purchases;
    private final InventoryService inventory;
    private final DailyJobService job;
    private final SavingsPlanService savings;

    /** Deletes everything the demo account owns and loads the persona again. Refuses any other account. */
    @Transactional
    public Result reseed(long userId) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        if (!user.isDemo()) {
            throw new BusinessException("DEMO_ONLY", "Chỉ tài khoản demo mới nạp lại được dữ liệu mẫu", HttpStatus.FORBIDDEN);
        }
        PersonaData persona = PersonaData.load();

        wipe(userId);
        // wipe() cleared the persistence context, so the user has to be loaded again to save these changes.
        User demo = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        demo.setOpeningBalance(persona.openingBalance());
        demo.setSimulatedToday(PersonaData.TODAY);

        // Linh's bills predate the statement (08–11/2026): this month's, whose due date may already be behind
        // PersonaData.TODAY, are still to be recorded when the clock moves on.
        persona.bills().forEach(b -> bills.create(userId,
                new BillRequest(b.name(), b.amount(), b.dayOfMonth(), b.categoryCode(), b.active()),
                YearMonth.from(PersonaData.TODAY)));
        persona.budgets().forEach(b -> budgets.upsert(userId, b.month(), b.categoryCode(), b.limit()));
        persona.money().forEach(m -> record(userId, m));
        persona.purchases().forEach(p -> buy(userId, p));

        // The daily job of the starting day: items about to run out, rent about to be due.
        int notifications = job.runDay(userId, PersonaData.TODAY);
        savings.create(userId, new CreateGoalRequest(GOAL_NAME, GOAL_AMOUNT, GOAL_MONTHS, GOAL_START));
        return new Result(PersonaData.TODAY, true, notifications, 0);
    }

    private void record(long userId, Money m) {
        transactions.record(userId, m.income() ? TransactionType.INCOME : TransactionType.EXPENSE, m.amount(), m.date(),
                categories.getByCode(m.categoryCode()), m.description(), m.source(), null);
    }

    private void buy(long userId, Purchase p) {
        if (p.inStatement()) {
            purchases.save(userId, new PurchaseRequest(p.date(), p.merchant(), List.of(new PurchaseLineRequest(
                    p.name(), p.categoryCode(), p.quantity(), p.unitPrice(), p.sizeValue(), p.sizeUnit(),
                    p.expiryDate(), p.suggestedCycleDays()))), p.source(), null);
        } else {
            // Bought before the statement starts: it is in the cupboard, but no money moved in this period.
            inventory.recordPurchase(userId, new PurchaseLine(p.name(), categories.getByCode(p.categoryCode()),
                    p.quantity(), p.unitPrice(), p.sizeValue(), p.sizeUnit(), p.expiryDate(), p.suggestedCycleDays()),
                    p.date(), null);
        }
    }

    /** Children first, so foreign keys never block. */
    private void wipe(long userId) {
        List<String> deletes = List.of(
                "DELETE FROM savings_plan_months WHERE goal_id IN (SELECT id FROM savings_goals WHERE user_id = ?)",
                "DELETE FROM savings_plan_versions WHERE goal_id IN (SELECT id FROM savings_goals WHERE user_id = ?)",
                "DELETE FROM savings_goals WHERE user_id = ?",
                "DELETE FROM notifications WHERE user_id = ?",
                "DELETE FROM inventory_items WHERE user_id = ?",
                "DELETE FROM products WHERE user_id = ?",
                "DELETE FROM transactions WHERE user_id = ?",
                "DELETE FROM receipts WHERE user_id = ?",
                "DELETE FROM budgets WHERE user_id = ?",
                "DELETE FROM recurring_bills WHERE user_id = ?");
        deletes.forEach(sql -> jdbc.update(sql, userId));
        // Entities loaded before the raw deletes would be stale.
        em.flush();
        em.clear();
    }
}
