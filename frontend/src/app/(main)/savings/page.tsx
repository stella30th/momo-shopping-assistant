"use client";

import { SkeletonList } from "@/components/skeleton";
import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useState } from "react";
import { Badge, Button, Card, ErrorText, Field, Input, MoneyInput, Select } from "@/components/ui";
import { CutSuggestionsCard } from "@/features/advisor/cut-suggestions";
import { REASON_LABEL, savingsApi, type GoalInput, type SavingsPlan } from "@/features/savings/api";
import { MonthDetail } from "@/features/savings/month-detail";
import { PlanChart } from "@/features/savings/plan-chart";
import { formatDate, formatMonth, formatVnd, monthOf } from "@/lib/format";

export default function SavingsPage() {
  const goals = useQuery({ queryKey: ["savings-goals"], queryFn: savingsApi.list });
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [creating, setCreating] = useState(false);

  const list = goals.data ?? [];
  const current = selectedId ?? list.find((g) => g.status === "ACTIVE")?.id ?? list[0]?.id ?? null;
  const showForm = creating || (goals.isSuccess && list.length === 0);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold">Kế hoạch tiết kiệm</h1>
        <div className="flex items-center gap-2">
          {list.length > 1 && !showForm && (
            <Select value={current ?? ""} onChange={(e) => setSelectedId(Number(e.target.value))} className="w-auto">
              {list.map((g) => (
                <option key={g.id} value={g.id ?? ""}>
                  {g.name}
                </option>
              ))}
            </Select>
          )}
          {list.length > 0 && (
            <Button variant="secondary" onClick={() => setCreating(!creating)}>
              {creating ? "Xem kế hoạch" : "Mục tiêu mới"}
            </Button>
          )}
        </div>
      </div>
      <ErrorText error={goals.error} />
      {showForm ? (
        <GoalForm
          onCreated={(id) => {
            setCreating(false);
            setSelectedId(id);
          }}
        />
      ) : (
        current != null && <GoalPlan goalId={current} />
      )}
    </div>
  );
}

// ------------------------------------------------------------------ create

function useDebounced<T>(value: T, ms: number) {
  const [v, setV] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setV(value), ms);
    return () => clearTimeout(t);
  }, [value, ms]);
  return v;
}

function GoalForm({ onCreated }: { onCreated: (id: number) => void }) {
  const qc = useQueryClient();
  const [name, setName] = useState("Quỹ du lịch");
  const [target, setTarget] = useState(30_000_000);
  const [months, setMonths] = useState(6);
  const [start, setStart] = useState(""); // yyyy-MM, empty = this month

  const input: GoalInput = {
    name: name.trim() || "Mục tiêu",
    targetAmount: target,
    months,
    startMonth: start ? `${start}-01` : undefined,
  };
  // Debounce a string: a new object every render would restart the timer forever.
  const debouncedKey = useDebounced(JSON.stringify(input), 400);
  const debounced = useMemo(() => JSON.parse(debouncedKey) as GoalInput, [debouncedKey]);
  const valid = debounced.targetAmount > 0 && debounced.months >= 1 && debounced.months <= 60;
  const preview = useQuery({
    queryKey: ["savings-preview", debounced],
    queryFn: () => savingsApi.preview(debounced),
    enabled: valid,
    placeholderData: keepPreviousData,
  });

  const create = useMutation({
    mutationFn: () => savingsApi.create(input),
    meta: { successMessage: "Đã tạo kế hoạch tiết kiệm" },
    onSuccess: (plan) => {
      qc.invalidateQueries({ queryKey: ["savings-goals"] });
      qc.invalidateQueries({ queryKey: ["notifications"] });
      onCreated(plan.goal.id!);
    },
  });

  const p = preview.data;
  return (
    <div className="space-y-4">
      <Card className="grid gap-3 sm:grid-cols-4">
        <Field label="Tên mục tiêu">
          <Input value={name} onChange={(e) => setName(e.target.value)} maxLength={100} />
        </Field>
        <Field label="Số tiền cần để dành">
          <MoneyInput value={target} onChange={setTarget} />
        </Field>
        <Field label="Số tháng">
          <Input type="number" min={1} max={60} value={months} onChange={(e) => setMonths(Math.max(0, Math.min(60, Number(e.target.value))))} />
        </Field>
        <Field label="Bắt đầu từ tháng">
          <Input type="month" value={start} onChange={(e) => setStart(e.target.value)} />
        </Field>
      </Card>

      <ErrorText error={preview.error} />
      {p && (
        <Card className="space-y-3">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <h2 className="font-semibold">Xem trước kế hoạch</h2>
            <span className="text-sm text-zinc-500">
              {formatMonth(monthOf(p.months[0]?.month ?? ""))} → {formatMonth(monthOf(p.months.at(-1)?.month ?? ""))}
            </span>
          </div>
          {p.feasible ? (
            <p className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
              Đủ {formatVnd(p.plannedTotal)}: tháng nhiều đồ cần mua lại sẽ để dành ít, tháng nhẹ gánh nhiều hơn.
            </p>
          ) : (
            <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">
              Với thu chi hiện tại chỉ để dành được tối đa {formatVnd(p.plannedTotal)}, còn thiếu {formatVnd(p.shortfall)}.
              {p.minMonths != null && <> Cần khoảng {p.minMonths} tháng, hoặc giảm số tiền mục tiêu.</>}
            </p>
          )}
          <PlanChart months={p.months} goal={p.goal.targetAmount} />
          <MonthTable plan={p} />
          <div className="flex justify-end">
            <Button disabled={!p.feasible || create.isPending || !name.trim()} onClick={() => create.mutate()}>
              {create.isPending ? "Đang tạo…" : "Tạo kế hoạch"}
            </Button>
          </div>
          <ErrorText error={create.error} />
        </Card>
      )}
      {!p && preview.isFetching && <p className="text-sm text-zinc-500">Đang tính kế hoạch…</p>}
    </div>
  );
}

// ------------------------------------------------------------------ view

function GoalPlan({ goalId }: { goalId: number }) {
  const qc = useQueryClient();
  const [version, setVersion] = useState<number | undefined>(undefined);
  const [selected, setSelected] = useState<string | null>(null);
  const plan = useQuery({
    queryKey: ["savings-plan", goalId, version ?? "current"],
    queryFn: () => savingsApi.plan(goalId, version),
    placeholderData: keepPreviousData,
  });
  const rebalance = useMutation({
    mutationFn: () => savingsApi.rebalance(goalId),
    meta: { successMessage: "Đã tái cân bằng kế hoạch" },
    onSuccess: () => {
      setVersion(undefined);
      qc.invalidateQueries({ queryKey: ["savings-plan", goalId] });
      qc.invalidateQueries({ queryKey: ["savings-goals"] });
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });

  // Switching goals or versions keeps the selected month only if it still exists.
  useEffect(() => setVersion(undefined), [goalId]);

  const p = plan.data;
  if (plan.error) return <ErrorText error={plan.error} />;
  if (!p) return <SkeletonList count={3} lines={3} />;

  const g = p.goal;
  const isCurrent = p.version === g.currentVersion;
  const selectedMonth = p.months.find((m) => m.month === selected) ?? heaviest(p);
  const progress = Math.min(100, Math.round((p.savedSoFar / g.targetAmount) * 100));

  return (
    <div className="space-y-4">
      <Card className="space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-semibold">{g.name}</h2>
              {g.status === "DONE" && <Badge color="green">Đã kết thúc</Badge>}
            </div>
            <p className="text-sm text-zinc-500">
              {formatVnd(g.targetAmount)} trong {g.months} tháng, từ {formatMonth(monthOf(g.startMonth))}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Select
              value={p.version}
              onChange={(e) => {
                const v = Number(e.target.value);
                setVersion(v === g.currentVersion ? undefined : v);
              }}
              className="w-auto"
            >
              {p.versions.map((v) => (
                <option key={v.version} value={v.version}>
                  v{v.version} · {REASON_LABEL[v.reason]}
                  {v.version === g.currentVersion ? " (hiện tại)" : ""}
                </option>
              ))}
            </Select>
            {g.status === "ACTIVE" && (
              <Button variant="secondary" disabled={rebalance.isPending} onClick={() => rebalance.mutate()}>
                {rebalance.isPending ? "Đang tính…" : "Tái cân bằng"}
              </Button>
            )}
          </div>
        </div>
        <div className="space-y-1">
          <div className="h-2 overflow-hidden rounded-full bg-zinc-100">
            <div className="h-full bg-brand" style={{ width: `${progress}%` }} />
          </div>
          <p className="text-sm text-zinc-600">
            Đã để dành {formatVnd(p.savedSoFar)} / {formatVnd(g.targetAmount)} · Kế hoạch cộng lại {formatVnd(p.plannedTotal)}
          </p>
        </div>
        {!isCurrent && (
          <p className="rounded-lg bg-zinc-100 px-3 py-2 text-sm text-zinc-700">Đang xem phiên bản cũ v{p.version}.</p>
        )}
        {!p.feasible && (
          <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">
            Kế hoạch đang thiếu {formatVnd(p.shortfall)} so với mục tiêu. Hãy giảm chi tiêu co giãn hoặc kéo dài thời gian.
          </p>
        )}
        <ErrorText error={rebalance.error} />
        <PlanChart months={p.months} goal={g.targetAmount} selected={selectedMonth?.month} onSelect={setSelected} />
        <p className="text-xs text-zinc-500">Bấm vào một tháng trên biểu đồ để xem vì sao tháng đó để dành nhiều hay ít. ✓ = tháng đã chốt.</p>
      </Card>

      <div className="grid grid-cols-[minmax(0,1fr)] gap-4 lg:grid-cols-[minmax(0,1fr)_360px]">
        <Card className="min-w-0">
          <MonthTable plan={p} selected={selectedMonth?.month} onSelect={setSelected} />
        </Card>
        {selectedMonth && <MonthDetail month={selectedMonth} all={p.months} goalId={goalId} current={isCurrent} />}
      </div>

      {g.status === "ACTIVE" && isCurrent && <CutSuggestionsCard goalId={goalId} />}

      <Card className="space-y-2">
        <h3 className="font-semibold">Lịch sử tái cân bằng</h3>
        <ul className="space-y-2 text-sm">
          {[...p.versions].reverse().map((v) => (
            <li key={v.version} className="flex flex-wrap gap-x-2">
              <button className="font-medium text-brand underline" onClick={() => setVersion(v.version === g.currentVersion ? undefined : v.version)}>
                v{v.version}
              </button>
              <span className="text-zinc-500">{formatDate(v.createdAt.slice(0, 10))}</span>
              <Badge color={v.reason === "OVERSPEND" ? "red" : v.reason === "INITIAL" ? "gray" : "brand"}>{REASON_LABEL[v.reason]}</Badge>
              {v.note && <span className="w-full text-zinc-600">{v.note}</span>}
            </li>
          ))}
        </ul>
      </Card>
    </div>
  );
}

/** The month with the most repurchases among the open ones: the interesting one to explain first. */
function heaviest(p: SavingsPlan) {
  const open = p.months.filter((m) => m.actual == null);
  return [...(open.length ? open : p.months)].sort((a, b) => b.reorderFc - a.reorderFc)[0];
}

function MonthTable({ plan, selected, onSelect }: { plan: SavingsPlan; selected?: string; onSelect?: (m: string) => void }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead className="text-left text-zinc-500">
          <tr>
            <th className="py-1 pr-2 font-normal">Tháng</th>
            <th className="py-1 pr-2 text-right font-normal">Tái mua</th>
            <th className="py-1 pr-2 text-right font-normal">Có thể để dành</th>
            <th className="py-1 pr-2 text-right font-normal">Kế hoạch</th>
            <th className="py-1 text-right font-normal">Thực tế</th>
          </tr>
        </thead>
        <tbody className="divide-y">
          {plan.months.map((m) => {
            const change = m.previousPlanned != null && m.actual == null ? m.planned - m.previousPlanned : 0;
            return (
              <tr
                key={m.month}
                onClick={() => onSelect?.(m.month)}
                className={`${onSelect ? "cursor-pointer hover:bg-zinc-50" : ""} ${m.month === selected ? "bg-brand/5" : ""}`}
              >
                <td className="py-1.5 pr-2">{formatMonth(monthOf(m.month))}</td>
                <td className="py-1.5 pr-2 text-right tabular-nums">{formatVnd(m.reorderFc)}</td>
                <td className="py-1.5 pr-2 text-right tabular-nums">{formatVnd(m.capacity)}</td>
                <td className="py-1.5 pr-2 text-right font-medium tabular-nums">
                  {formatVnd(m.planned)}
                  {change !== 0 && (
                    <span className={`ml-1 text-xs ${change > 0 ? "text-amber-700" : "text-emerald-700"}`}>
                      {change > 0 ? "+" : "−"}
                      {formatVnd(Math.abs(change))}
                    </span>
                  )}
                </td>
                <td className="py-1.5 text-right tabular-nums">{m.actual != null ? formatVnd(m.actual) : "—"}</td>
              </tr>
            );
          })}
        </tbody>
        <tfoot>
          <tr className="border-t font-medium">
            <td className="py-1.5 pr-2">Tổng</td>
            <td />
            <td />
            <td className="py-1.5 pr-2 text-right tabular-nums">{formatVnd(plan.months.reduce((s, m) => s + (m.actual ?? m.planned), 0))}</td>
            <td className="py-1.5 text-right tabular-nums">{formatVnd(plan.savedSoFar)}</td>
          </tr>
        </tfoot>
      </table>
    </div>
  );
}
