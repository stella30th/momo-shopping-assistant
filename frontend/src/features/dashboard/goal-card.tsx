"use client";

import clsx from "clsx";
import Link from "next/link";
import { Badge, Card } from "@/components/ui";
import type { Dashboard } from "@/features/dashboard/api";
import { formatMonth, formatVnd, monthOf } from "@/lib/format";

export function GoalCard({ goal }: { goal: Dashboard["goal"] }) {
  if (!goal) {
    return (
      <Card className="space-y-1">
        <h2 className="font-semibold">Mục tiêu tiết kiệm</h2>
        <p className="text-sm text-zinc-500">
          Bạn chưa có mục tiêu nào.{" "}
          <Link href="/savings" className="font-medium text-brand hover:opacity-80">
            Tạo kế hoạch →
          </Link>
        </p>
      </Card>
    );
  }

  const total = Math.min(100, Math.round((goal.savedSoFar / goal.targetAmount) * 100));
  const currentLabel = goal.currentMonth ? `tháng ${formatMonth(monthOf(goal.currentMonth))}` : "tháng này";
  const last = goal.lastMonth ?? null;
  const lastLabel = last?.month ? formatMonth(monthOf(last.month)) : null;

  return (
    <Card className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <h2 className="text-base font-semibold text-zinc-900">{goal.name}</h2>
          <Badge color="gray">Kế hoạch v{goal.version}</Badge>
        </div>
        <Link
          href="/savings"
          className="group inline-flex items-center gap-1 text-sm font-medium text-brand transition hover:opacity-80"
        >
          <span>Xem kế hoạch</span>
          <span aria-hidden className="transition-transform group-hover:translate-x-0.5">
            →
          </span>
        </Link>
      </div>

      {/* Tầng 1: Tổng tích lũy (các tháng đã chốt) */}
      <div className="space-y-2">
        <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
          <span className="text-xs font-medium text-zinc-500">Tổng tích lũy (các tháng đã chốt)</span>
          <div className="flex items-baseline gap-1.5 tabular-nums">
            <span className="text-sm font-semibold text-zinc-900">{formatVnd(goal.savedSoFar)}</span>
            <span className="text-xs text-zinc-500">/ {formatVnd(goal.targetAmount)}</span>
            <span className="text-xs font-medium text-brand">({total}%)</span>
          </div>
        </div>
        <div className="h-2.5 overflow-hidden rounded-full bg-zinc-100">
          <div className="h-full rounded-full bg-brand transition-all" style={{ width: `${total}%` }} />
        </div>
      </div>

      {/* Tầng 2: Tiến độ tháng trước & ghi chú kế hoạch kỳ hiện tại */}
      <div className="space-y-2 border-t border-zinc-100 pt-3">
        {last && lastLabel && last.inPlan && last.planned !== null ? (
          <LastMonthInPlan
            lastLabel={lastLabel}
            saved={last.saved}
            planned={last.planned}
            currentLabel={currentLabel}
            monthPlanned={goal.monthPlanned}
          />
        ) : last && lastLabel ? (
          <>
            <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
              <span className="text-xs font-medium text-zinc-600">Phần dư/tích lũy tháng {lastLabel}</span>
              <span className="text-sm font-semibold text-zinc-900 tabular-nums">{formatVnd(last.saved)}</span>
            </div>
            <p className="text-xs text-zinc-500 tabular-nums">
              Kế hoạch {currentLabel}: <span className="font-medium text-zinc-700">{formatVnd(goal.monthPlanned)}</span>
            </p>
          </>
        ) : (
          <p className="text-xs text-zinc-500 tabular-nums">
            Chưa có dữ liệu tháng trước · Kế hoạch {currentLabel}:{" "}
            <span className="font-medium text-zinc-700">{formatVnd(goal.monthPlanned)}</span>
          </p>
        )}
      </div>

      {!goal.feasible && (
        <div className="flex items-center gap-2 rounded-xl bg-amber-50 px-3 py-2 text-xs font-medium text-amber-900">
          <svg
            aria-hidden
            viewBox="0 0 20 20"
            fill="currentColor"
            className="h-4 w-4 shrink-0 text-amber-600"
          >
            <path
              fillRule="evenodd"
              d="M8.485 2.495c.673-1.167 2.357-1.167 3.03 0l6.28 10.875c.673 1.167-.17 2.625-1.516 2.625H3.72c-1.347 0-2.189-1.458-1.515-2.625L8.485 2.495ZM10 6a.75.75 0 0 1 .75.75v3.5a.75.75 0 0 1-1.5 0v-3.5A.75.75 0 0 1 10 6Zm0 9a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z"
              clipRule="evenodd"
            />
          </svg>
          <span>Kế hoạch kỳ này đang thiếu so với mục tiêu.</span>
        </div>
      )}
    </Card>
  );
}

function LastMonthInPlan({
  lastLabel,
  saved,
  planned,
  currentLabel,
  monthPlanned,
}: {
  lastLabel: string;
  saved: number;
  planned: number;
  currentLabel: string;
  monthPlanned: number;
}) {
  const met = saved >= planned;
  const pct = planned > 0 ? Math.min(100, Math.round((saved / planned) * 100)) : 100;
  const shortfall = planned - saved;

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-medium text-zinc-600">Tháng {lastLabel}</span>
          <Badge color={met ? "green" : "amber"}>{met ? "Đạt kế hoạch" : `Thiếu ${formatVnd(shortfall)}`}</Badge>
        </div>
        <div className="flex items-baseline gap-1 tabular-nums">
          <span className="text-sm font-semibold text-zinc-900">{formatVnd(saved)}</span>
          <span className="text-xs text-zinc-500">/ {formatVnd(planned)}</span>
        </div>
      </div>
      <div className="h-2 overflow-hidden rounded-full bg-zinc-100">
        <div
          className={clsx("h-full rounded-full transition-all", met ? "bg-emerald-500" : "bg-amber-500")}
          style={{ width: `${pct}%` }}
        />
      </div>
      <p className="text-xs text-zinc-500 tabular-nums">
        Kế hoạch {currentLabel}: <span className="font-medium text-zinc-700">{formatVnd(monthPlanned)}</span>
      </p>
    </>
  );
}
