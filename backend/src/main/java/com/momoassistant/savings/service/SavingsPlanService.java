package com.momoassistant.savings.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.notification.domain.NotificationType;
import com.momoassistant.notification.service.NotificationService;
import com.momoassistant.savings.domain.PlanMonth;
import com.momoassistant.savings.domain.PlanVersion;
import com.momoassistant.savings.domain.PlanVersion.Reason;
import com.momoassistant.savings.domain.SavingsAllocator;
import com.momoassistant.savings.domain.SavingsAllocator.MonthInput;
import com.momoassistant.savings.domain.SavingsAllocator.MonthPlan;
import com.momoassistant.savings.domain.SavingsAllocator.Plan;
import com.momoassistant.savings.domain.SavingsGoal;
import com.momoassistant.savings.dto.SavingsDtos.CreateGoalRequest;
import com.momoassistant.savings.dto.SavingsDtos.GoalDto;
import com.momoassistant.savings.dto.SavingsDtos.MonthDto;
import com.momoassistant.savings.dto.SavingsDtos.PlanDto;
import com.momoassistant.savings.dto.SavingsDtos.ReorderItemDto;
import com.momoassistant.savings.dto.SavingsDtos.VersionDto;
import com.momoassistant.savings.repository.PlanMonthRepository;
import com.momoassistant.savings.repository.PlanVersionRepository;
import com.momoassistant.savings.repository.SavingsGoalRepository;
import com.momoassistant.savings.service.PlanForecaster.MonthForecast;
import com.momoassistant.scheduler.DailyJobService.DayProcessedEvent;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

/** Savings goals and their versioned monthly plans (spec 6.4–6.6). */
@Service
@RequiredArgsConstructor
public class SavingsPlanService {

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MM/yyyy");

    private final SavingsGoalRepository goals;
    private final PlanVersionRepository versions;
    private final PlanMonthRepository planMonths;
    private final PlanForecaster forecaster;
    private final TransactionRepository transactions;
    private final NotificationService notifications;
    private final AppClock clock;
    private final JsonMapper json;

    // ---------------------------------------------------------------- create / read

    /** The plan a new goal would get, without saving anything. */
    @Transactional(readOnly = true)
    public PlanDto preview(long userId, CreateGoalRequest req) {
        LocalDate today = clock.today(userId);
        YearMonth start = startMonth(req, today);
        SavingsGoal draft = new SavingsGoal(userId, req.name(), req.targetAmount(), start, req.months());
        List<MonthForecast> fc = forecaster.forecast(userId, today, draft.firstMonth(), draft.lastMonth());
        Plan plan = SavingsAllocator.allocate(inputs(fc), req.targetAmount());
        List<MonthDto> months = new ArrayList<>();
        for (int i = 0; i < fc.size(); i++) {
            months.add(monthDto(plan.months().get(i), fc.get(i), null));
        }
        return new PlanDto(GoalDto.of(draft), 0, List.of(), months, plan.plannedTotal(), 0, plan.feasible(),
                plan.shortfall(), plan.minMonths());
    }

    @Transactional
    public PlanDto create(long userId, CreateGoalRequest req) {
        LocalDate today = clock.today(userId);
        SavingsGoal goal = new SavingsGoal(userId, req.name().trim(), req.targetAmount(), startMonth(req, today),
                req.months());
        List<MonthForecast> fc = forecaster.forecast(userId, today, goal.firstMonth(), goal.lastMonth());
        Plan plan = SavingsAllocator.allocate(inputs(fc), goal.getTargetAmount());
        if (!plan.feasible()) {
            String more = plan.minMonths() != null ? ", cần khoảng " + plan.minMonths() + " tháng" : "";
            throw new BusinessException("GOAL_UNREACHABLE", "Với thu chi hiện tại, kế hoạch còn thiếu "
                    + Vnd.format(plan.shortfall()) + more + ". Hãy giảm số tiền hoặc tăng số tháng.");
        }
        goals.save(goal);
        versions.save(new PlanVersion(goal.getId(), 1, Reason.INITIAL, null));
        for (int i = 0; i < fc.size(); i++) {
            planMonths.save(newMonth(goal.getId(), 1, plan.months().get(i), fc.get(i), null));
        }
        return plan(userId, goal.getId(), null);
    }

    @Transactional(readOnly = true)
    public List<GoalDto> list(long userId) {
        return goals.findByUserIdOrderByIdDesc(userId).stream().map(GoalDto::of).toList();
    }

    @Transactional(readOnly = true)
    public PlanDto plan(long userId, long goalId, Integer version) {
        SavingsGoal goal = owned(userId, goalId);
        int v = version == null ? goal.getCurrentVersion() : version;
        List<PlanMonth> months = planMonths.findByGoalIdAndVersionOrderByMonthAsc(goalId, v);
        if (months.isEmpty()) {
            throw new NotFoundException("Không có phiên bản kế hoạch v" + v);
        }
        Map<LocalDate, Long> previous = new HashMap<>();
        if (v > 1) {
            planMonths.findByGoalIdAndVersionOrderByMonthAsc(goalId, v - 1)
                    .forEach(pm -> previous.put(pm.getMonth(), pm.getPlannedAmount()));
        }
        List<MonthDto> dtos = months.stream().map(pm -> monthDto(pm, previous.get(pm.getMonth()))).toList();
        long saved = months.stream().filter(pm -> pm.getActualAmount() != null).mapToLong(PlanMonth::getActualAmount).sum();
        long open = months.stream().filter(pm -> pm.getActualAmount() == null).mapToLong(PlanMonth::getPlannedAmount).sum();
        long shortfall = Math.max(0, goal.getTargetAmount() - saved - open);
        return new PlanDto(GoalDto.of(goal), v,
                versions.findByGoalIdOrderByVersionAsc(goalId).stream().map(VersionDto::of).toList(),
                dtos, saved + open, saved, shortfall == 0, shortfall, null);
    }

    @Transactional
    public PlanDto rebalance(long userId, long goalId) {
        SavingsGoal goal = owned(userId, goalId);
        if (goal.getStatus() != SavingsGoal.Status.ACTIVE) {
            throw new BusinessException("GOAL_CLOSED", "Mục tiêu này đã kết thúc");
        }
        replan(goal, clock.today(userId), Reason.MANUAL, "Cập nhật theo dữ liệu thu chi mới nhất.", Map.of());
        return plan(userId, goalId, null);
    }

    // ---------------------------------------------------------------- daily job (spec 6.6)

    @EventListener
    @Transactional
    public void onDayProcessed(DayProcessedEvent e) {
        for (SavingsGoal goal : goals.findByUserIdAndStatus(e.userId(), SavingsGoal.Status.ACTIVE)) {
            if (e.day().getDayOfMonth() == 1) {
                closePreviousMonth(goal, e.day());
            } else {
                checkOverspend(goal, e.day());
            }
        }
    }

    /** Day 1: the month before is over; record what was really saved and spread the gap over what is left. */
    private void closePreviousMonth(SavingsGoal goal, LocalDate day) {
        YearMonth closed = YearMonth.from(day).minusMonths(1);
        if (!goal.covers(closed)) {
            return;
        }
        PlanMonth row = currentRow(goal, closed);
        if (row == null || row.getActualAmount() != null) {
            return;
        }
        long actual = actualSaved(goal.getUserId(), closed);
        String note = label(closed) + ": tiết kiệm được " + Vnd.format(actual) + " / kế hoạch "
                + Vnd.format(row.getPlannedAmount()) + ".";
        replan(goal, day, Reason.MONTH_CLOSED, note, Map.of());
    }

    /**
     * Spending this month already passed income − planned: this month cannot save its share, so lower it to
     * what is still possible and spread the rest over the following months. Once per month.
     */
    private void checkOverspend(SavingsGoal goal, LocalDate day) {
        YearMonth month = YearMonth.from(day);
        if (!goal.covers(month) || month.equals(goal.lastMonth())) {
            return;
        }
        PlanMonth row = currentRow(goal, month);
        if (row == null || row.getActualAmount() != null || row.getPlannedAmount() <= 0) {
            return;
        }
        long spent = transactions.sumAmount(goal.getUserId(), TransactionType.EXPENSE, month.atDay(1), day);
        long allowed = row.getIncomeFc() - row.getPlannedAmount();
        if (spent <= allowed
                || versions.existsByGoalIdAndReasonAndNoteStartingWith(goal.getId(), Reason.OVERSPEND, label(month))) {
            return;
        }
        long stillPossible = Math.max(0, row.getIncomeFc() - spent) / SavingsAllocator.ROUND_TO * SavingsAllocator.ROUND_TO;
        String note = label(month) + ": đã chi " + Vnd.format(spent) + ", vượt mức dự kiến " + Vnd.format(allowed)
                + ". Tháng này chỉ còn giữ được " + Vnd.format(stillPossible) + ".";
        replan(goal, day, Reason.OVERSPEND, note, Map.of(month, stillPossible));
    }

    /**
     * New plan version: closed months keep what was actually saved, {@code pinned} months keep the given amount,
     * the remaining months are forecast again from today's data and share what is still missing.
     */
    private void replan(SavingsGoal goal, LocalDate today, Reason reason, String note, Map<YearMonth, Long> pinned) {
        int oldVersion = goal.getCurrentVersion();
        int newVersion = oldVersion + 1;
        String fullNote = note;
        YearMonth current = YearMonth.from(today);
        List<PlanMonth> old = planMonths.findByGoalIdAndVersionOrderByMonthAsc(goal.getId(), oldVersion);

        List<PlanMonth> next = new ArrayList<>();
        List<YearMonth> open = new ArrayList<>();
        long locked = 0;
        for (PlanMonth pm : old) {
            YearMonth m = pm.yearMonth();
            if (m.isBefore(current)) {
                long actual = pm.getActualAmount() != null ? pm.getActualAmount() : actualSaved(goal.getUserId(), m);
                next.add(pm.copyTo(newVersion, actual));
                locked += actual;
            } else if (pinned.containsKey(m)) {
                next.add(pm.copyWithPlanned(newVersion, pinned.get(m)));
                locked += pinned.get(m);
            } else {
                open.add(m);
            }
        }
        if (!open.isEmpty()) {
            List<MonthForecast> fc = forecaster.forecast(goal.getUserId(), today, open.get(0), open.get(open.size() - 1));
            Plan plan = SavingsAllocator.allocate(inputs(fc), Math.max(0, goal.getTargetAmount() - locked));
            for (int i = 0; i < fc.size(); i++) {
                next.add(newMonth(goal.getId(), newVersion, plan.months().get(i), fc.get(i), null));
            }
            if (!plan.feasible()) {
                fullNote = (note == null ? "" : note + " ") + "Với thu chi mới, các tháng còn lại chỉ để dành được tối đa "
                        + Vnd.format(plan.plannedTotal()) + ", còn thiếu " + Vnd.format(plan.shortfall())
                        + " so với mục tiêu.";
            }
        } else if (pinned.isEmpty()) {
            // Every month is closed: the plan period is over.
            goal.setStatus(SavingsGoal.Status.DONE);
        }

        versions.save(new PlanVersion(goal.getId(), newVersion, reason, fullNote));
        planMonths.saveAll(next);
        goal.setCurrentVersion(newVersion);

        String change = describeChange(old, next);
        notifications.raise(goal.getUserId(), today, new NotificationService.Draft(NotificationType.PLAN_REBALANCED,
                "Kế hoạch \"" + goal.getName() + "\" đã cân bằng lại (v" + newVersion + ")",
                (fullNote == null ? "" : fullNote + " ") + change, "SAVINGS_GOAL", goal.getId(), "v" + newVersion));
    }

    /** "Các tháng còn lại tăng 1.200.000đ (02/2027 +400.000đ…)" for the notification. */
    private static String describeChange(List<PlanMonth> old, List<PlanMonth> next) {
        Map<LocalDate, Long> before = new HashMap<>();
        old.forEach(pm -> before.put(pm.getMonth(), pm.getPlannedAmount()));
        long diff = 0;
        for (PlanMonth pm : next) {
            if (pm.getActualAmount() == null) {
                diff += pm.getPlannedAmount() - before.getOrDefault(pm.getMonth(), 0L);
            }
        }
        if (diff == 0) {
            return "Các tháng còn lại giữ nguyên.";
        }
        return "Các tháng còn lại " + (diff > 0 ? "tăng " : "giảm ") + Vnd.format(Math.abs(diff)) + " tổng cộng.";
    }

    // ---------------------------------------------------------------- helpers

    private SavingsGoal owned(long userId, long goalId) {
        return goals.findByIdAndUserId(goalId, userId).orElseThrow(() -> new NotFoundException("Không tìm thấy mục tiêu"));
    }

    private PlanMonth currentRow(SavingsGoal goal, YearMonth month) {
        return planMonths.findByGoalIdAndVersionOrderByMonthAsc(goal.getId(), goal.getCurrentVersion()).stream()
                .filter(pm -> pm.yearMonth().equals(month))
                .findFirst()
                .orElse(null);
    }

    /** Spec 6.6: actual saving of a month = income − spending, never negative. */
    private long actualSaved(long userId, YearMonth m) {
        long in = transactions.sumAmount(userId, TransactionType.INCOME, m.atDay(1), m.atEndOfMonth());
        long out = transactions.sumAmount(userId, TransactionType.EXPENSE, m.atDay(1), m.atEndOfMonth());
        return Math.max(0, in - out);
    }

    private static YearMonth startMonth(CreateGoalRequest req, LocalDate today) {
        YearMonth current = YearMonth.from(today);
        YearMonth start = req.startMonth() == null ? current : YearMonth.from(req.startMonth());
        if (start.isBefore(current)) {
            throw new BusinessException("START_IN_PAST", "Tháng bắt đầu không được trước tháng hiện tại");
        }
        return start;
    }

    private static String label(YearMonth m) {
        return "Tháng " + m.format(MONTH_LABEL);
    }

    private static List<MonthInput> inputs(List<MonthForecast> fc) {
        return fc.stream().map(MonthForecast::input).toList();
    }

    private PlanMonth newMonth(long goalId, int version, MonthPlan p, MonthForecast fc, Long actual) {
        MonthInput in = p.input();
        List<ReorderItemDto> items = fc.reorders().stream()
                .map(r -> new ReorderItemDto(r.productId(), r.name(), r.on(), r.price())).toList();
        return PlanMonth.builder()
                .goalId(goalId)
                .version(version)
                .month(in.month())
                .incomeFc(in.income())
                .fixedFc(in.fixed())
                .livingFc(in.living())
                .reorderFc(in.reorder())
                .capacity(p.capacity())
                .plannedAmount(p.planned())
                .actualAmount(actual)
                .reorderItems(json.writeValueAsString(items))
                .build();
    }

    private static MonthDto monthDto(MonthPlan p, MonthForecast fc, Long previous) {
        MonthInput in = p.input();
        return new MonthDto(in.month().atDay(1), in.income(), in.fixed(), in.living(), in.reorder(), in.buffer(),
                p.capacity(), p.planned(), null, previous,
                fc.reorders().stream().map(r -> new ReorderItemDto(r.productId(), r.name(), r.on(), r.price())).toList());
    }

    private MonthDto monthDto(PlanMonth pm, Long previous) {
        List<ReorderItemDto> items = List.of(json.readValue(pm.getReorderItems(), ReorderItemDto[].class));
        return new MonthDto(pm.getMonth(), pm.getIncomeFc(), pm.getFixedFc(), pm.getLivingFc(), pm.getReorderFc(),
                pm.getIncomeFc() * SavingsAllocator.BUFFER_PERCENT / 100, pm.getCapacity(), pm.getPlannedAmount(),
                pm.getActualAmount(), previous, items);
    }
}
