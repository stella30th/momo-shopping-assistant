package com.momoassistant.advisor.dto;

import java.util.List;

import com.momoassistant.advisor.domain.CutSuggester.Kind;
import com.momoassistant.advisor.domain.PurchaseChecker.Facts;
import com.momoassistant.category.domain.Elasticity;
import com.momoassistant.common.money.Vnd;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class AdvisorDtos {

    private AdvisorDtos() {}

    /** @param categoryCode optional: taken from a similar cupboard item, else "OTHER" */
    public record PurchaseCheckRequest(
            @NotBlank(message = "Nhập tên món") @Size(max = 200) String name,
            @NotNull(message = Vnd.MSG_POSITIVE) @Positive(message = Vnd.MSG_POSITIVE)
            @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) Long price,
            String categoryCode) {}

    /**
     * @param advice      2–4 sentences from the AI, or a fixed template
     * @param aiGenerated false when the template was used
     */
    public record PurchaseCheckResponse(String categoryCode, String categoryName, Facts facts, String advice,
            boolean aiGenerated) {}

    /** @param text AI wording, or null when the AI is off or failed (the page then shows its own sentence) */
    public record MonthExplanationDto(String text) {}

    public record SuggestionDto(Kind kind, Long refId, String label, Elasticity elasticity, long current,
            long monthlySave, long periodSave, int percent, String message) {}

    public record CutSuggestionsDto(String goalName, int monthsLeft, long totalPeriodSave, List<SuggestionDto> items,
            String summary, boolean aiGenerated) {}
}
