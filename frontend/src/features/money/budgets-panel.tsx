"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import clsx from "clsx";
import { Button, Card, ErrorText, Field, MoneyInput, Select } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatMonth, formatVnd } from "@/lib/format";
import { moneyApi } from "./api";

export function BudgetsPanel({ month }: { month: string }) {
  const qc = useQueryClient();
  const budgets = useQuery({ queryKey: ["budgets", month], queryFn: () => moneyApi.budgets(month) });
  const remove = useMutation({ mutationFn: moneyApi.deleteBudget, meta: { successMessage: "Đã xóa ngân sách" }, onSuccess: () => qc.invalidateQueries({ queryKey: ["budgets"] }) });

  return (
    <div className="grid gap-4 lg:grid-cols-[1fr_320px]">
      <Card className="space-y-4">
        {budgets.data?.length === 0 && <p className="text-sm text-zinc-500">Chưa đặt ngân sách cho tháng {formatMonth(month)}.</p>}
        {budgets.data?.map((b) => {
          const pct = b.limitAmount > 0 ? Math.min(100, Math.round((b.spent / b.limitAmount) * 100)) : 100;
          const over = b.remaining < 0;
          return (
            <div key={b.id}>
              <div className="mb-1 flex items-center justify-between text-sm">
                <span className="font-medium">{b.categoryName}</span>
                <span className="flex items-center gap-2">
                  <span className={clsx(over && "font-semibold text-red-600")}>
                    {formatVnd(b.spent)} / {formatVnd(b.limitAmount)}
                  </span>
                  <Button variant="danger" className="px-2 py-1" onClick={() => remove.mutate(b.id)} aria-label="Xóa">
                    ✕
                  </Button>
                </span>
              </div>
              <div className="h-2 rounded-full bg-zinc-100">
                <div
                  className={clsx("h-2 rounded-full", over ? "bg-red-500" : pct >= 80 ? "bg-amber-500" : "bg-emerald-500")}
                  style={{ width: `${pct}%` }}
                />
              </div>
              {over && <p className="mt-1 text-xs text-red-600">Vượt {formatVnd(-b.remaining)}</p>}
            </div>
          );
        })}
      </Card>
      <BudgetForm month={month} />
    </div>
  );
}

function BudgetForm({ month }: { month: string }) {
  const qc = useQueryClient();
  const categories = useCategories();
  const [categoryCode, setCategoryCode] = useState("SNACK");
  const [limitAmount, setLimitAmount] = useState(0);
  const save = useMutation({
    mutationFn: moneyApi.upsertBudget,
    meta: { successMessage: "Đã lưu ngân sách" },
    onSuccess: (data) => {
      setLimitAmount(0);
      qc.setQueryData(["budgets", month], data);
    },
  });

  return (
    <Card>
      <h3 className="mb-3 font-semibold">Đặt ngân sách tháng {formatMonth(month)}</h3>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          save.mutate({ month, categoryCode, limitAmount });
        }}
      >
        <Field label="Danh mục">
          <Select value={categoryCode} onChange={(e) => setCategoryCode(e.target.value)}>
            {(categories.data ?? [])
              .filter((c) => c.code !== "INCOME")
              .map((c) => (
                <option key={c.code} value={c.code}>
                  {c.name}
                </option>
              ))}
          </Select>
        </Field>
        <Field label="Hạn mức (đ)">
          <MoneyInput value={limitAmount} onChange={setLimitAmount} required />
        </Field>
        <ErrorText error={save.error} />
        <Button className="w-full" disabled={save.isPending}>
          Lưu
        </Button>
      </form>
    </Card>
  );
}
