"use client";

import { SkeletonList } from "@/components/skeleton";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Button, Card, Tabs } from "@/components/ui";
import { useMe } from "@/features/auth/use-me";
import { moneyApi } from "@/features/money/api";
import { BillsPanel } from "@/features/money/bills-panel";
import { BudgetsPanel } from "@/features/money/budgets-panel";
import { TransactionsPanel } from "@/features/money/transactions-panel";
import { addMonths, formatMonth, formatVnd, monthOf } from "@/lib/format";

type Tab = "transactions" | "bills" | "budgets";

export default function MoneyPage() {
  const me = useMe();
  if (!me.data) return <SkeletonList count={2} lines={2} />;
  return <MoneyView today={me.data.today} />;
}

function MoneyView({ today }: { today: string }) {
  const [month, setMonth] = useState(monthOf(today));
  const [tab, setTab] = useState<Tab>("transactions");
  const summary = useQuery({ queryKey: ["summary", month], queryFn: () => moneyApi.summary(month) });

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold">Thu chi</h1>
        <div className="flex items-center gap-1">
          <Button variant="secondary" onClick={() => setMonth(addMonths(month, -1))} aria-label="Tháng trước">
            ‹
          </Button>
          <span className="w-20 text-center text-sm font-medium">{formatMonth(month)}</span>
          <Button variant="secondary" onClick={() => setMonth(addMonths(month, 1))} aria-label="Tháng sau">
            ›
          </Button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <Stat label="Thu trong tháng" value={summary.data?.income} className="text-emerald-600" />
        <Stat label="Chi trong tháng" value={summary.data?.expense} />
        <Stat label="Số dư hiện tại" value={summary.data?.balance} />
      </div>

      <Tabs<Tab>
        value={tab}
        onChange={setTab}
        tabs={[
          { value: "transactions", label: "Giao dịch" },
          { value: "bills", label: "Khoản cố định" },
          { value: "budgets", label: "Ngân sách" },
        ]}
      />

      {tab === "transactions" && <TransactionsPanel month={month} today={today} />}
      {tab === "bills" && <BillsPanel />}
      {tab === "budgets" && <BudgetsPanel month={month} />}
    </div>
  );
}

function Stat({ label, value, className }: { label: string; value?: number; className?: string }) {
  return (
    <Card>
      <p className="text-xs text-zinc-500">{label}</p>
      <p className={`mt-1 text-xl font-semibold ${className ?? ""}`}>{value === undefined ? "…" : formatVnd(value)}</p>
    </Card>
  );
}
