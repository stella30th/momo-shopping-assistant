package com.momoassistant.savings.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.savings.domain.PlanVersion;
import com.momoassistant.savings.domain.SavingsGoal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class SavingsDtos {

    private SavingsDtos() {}

    /** @param startMonth any day of the first month; defaults to the current month */
    public record CreateGoalRequest(
            @NotBlank(message = "Nhập tên mục tiêu") @Size(max = 100) String name,
            @NotNull(message = Vnd.MSG_POSITIVE) @Positive(message = Vnd.MSG_POSITIVE)
            @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) Long targetAmount,
            @NotNull(message = "Số tháng từ 1 đến 60") @Min(value = 1, message = "Số tháng từ 1 đến 60")
            @Max(value = 60, message = "Số tháng từ 1 đến 60") Integer months,
            LocalDate startMonth) {}

    public record ReorderItemDto(long productId, String name, LocalDate on, long price) {}

    /**
     * @param previousPlanned what the previous version planned for this month (null on v1), to show the change
     */
    public record MonthDto(LocalDate month, long incomeFc, long fixedFc, long livingFc, long reorderFc, long buffer,
            long capacity, long planned, Long actual, Long previousPlanned, List<ReorderItemDto> reorderItems) {}

    public record VersionDto(int version, PlanVersion.Reason reason, String note, OffsetDateTime createdAt) {

        public static VersionDto of(PlanVersion v) {
            return new VersionDto(v.getVersion(), v.getReason(), v.getNote(), v.getCreatedAt());
        }
    }

    /** {@code id} is null for a preview that is not saved yet. */
    public record GoalDto(Long id, String name, long targetAmount, LocalDate startMonth, int months,
            SavingsGoal.Status status, int currentVersion) {

        public static GoalDto of(SavingsGoal g) {
            return new GoalDto(g.getId(), g.getName(), g.getTargetAmount(), g.getStartMonth(), g.getMonths(),
                    g.getStatus(), g.getCurrentVersion());
        }
    }

    /**
     * @param savedSoFar actual savings of the closed months
     * @param shortfall  how much the plan misses the goal by (0 when it adds up)
     * @param minMonths  months needed at the average capacity, only when the goal is out of reach
     */
    public record PlanDto(GoalDto goal, int version, List<VersionDto> versions, List<MonthDto> months,
            long plannedTotal, long savedSoFar, boolean feasible, long shortfall, Integer minMonths) {}
}
