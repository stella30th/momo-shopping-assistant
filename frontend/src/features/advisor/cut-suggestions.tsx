"use client";

import { SkeletonList } from "@/components/skeleton";
import { useQuery } from "@tanstack/react-query";
import { Badge, Card, ErrorText } from "@/components/ui";
import { formatVnd } from "@/lib/format";
import { advisorApi } from "./api";

/** Spec 6.7: where to spend less to reach the goal. Amounts are computed; the wording may come from AI. */
export function CutSuggestionsCard({ goalId }: { goalId: number }) {
  // Under "savings-plan" so every plan refresh (rebalance, time travel) also refreshes the suggestions.
  const q = useQuery({ queryKey: ["savings-plan", goalId, "cuts"], queryFn: () => advisorApi.cutSuggestions(goalId) });

  return (
    <Card className="space-y-3">
      <div>
        <h3 className="font-semibold">Gợi ý cắt giảm</h3>
        <p className="text-xs text-zinc-500">Dựa trên chi tiêu co giãn 3 tháng gần nhất và các món trong tủ đồ.</p>
      </div>
      <ErrorText error={q.error} />
      {q.isLoading && <SkeletonList count={2} lines={2} />}
      {q.data && (
        <>
          <p className="rounded-lg bg-brand/5 px-3 py-2 text-sm text-zinc-800">{q.data.summary}</p>
          {q.data.items.length > 0 && (
            <ul className="divide-y divide-zinc-100 text-sm">
              {q.data.items.map((s) => (
                <li key={`${s.kind}-${s.refId ?? s.label}`} className="flex flex-wrap items-start justify-between gap-2 py-2">
                  <div className="min-w-0 flex-1 space-y-0.5">
                    <div className="flex items-center gap-2">
                      <span className="font-medium">{s.label}</span>
                      <Badge color={s.elasticity === "DISCRETIONARY" ? "red" : "amber"}>
                        {s.elasticity === "DISCRETIONARY" ? "Dễ cắt" : "Co giãn"}
                      </Badge>
                    </div>
                    <p className="text-zinc-600">{s.message}</p>
                  </div>
                  <span className="shrink-0 font-semibold text-emerald-600">+{formatVnd(s.periodSave)}</span>
                </li>
              ))}
            </ul>
          )}
          {q.data.items.length > 0 && (
            <p className="text-xs text-zinc-500">
              Tổng có thể để dành thêm {formatVnd(q.data.totalPeriodSave)} trong {q.data.monthsLeft} tháng còn lại.{" "}
              {q.data.aiGenerated ? "Phần tóm tắt do AI viết." : "Phần tóm tắt là câu mẫu."}
            </p>
          )}
        </>
      )}
    </Card>
  );
}
