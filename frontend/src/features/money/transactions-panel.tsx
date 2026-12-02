"use client";

import { SkeletonList } from "@/components/skeleton";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Badge, Button, Card, ErrorText, Field, Input, MoneyInput, Select } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { moneyApi, type TransactionType } from "./api";

const SOURCE_LABEL = { MANUAL: "Nhập tay", CSV: "CSV", RECEIPT: "Hóa đơn", BILL: "Cố định" } as const;

export function TransactionsPanel({ month, today }: { month: string; today: string }) {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: ["transactions", month], queryFn: () => moneyApi.transactions(month) });
  const remove = useMutation({
    mutationFn: moneyApi.deleteTransaction,
    meta: { successMessage: "Đã xóa giao dịch" },
    onSuccess: () => qc.invalidateQueries({ predicate: (q) => ["transactions", "summary", "budgets"].includes(q.queryKey[0] as string) }),
  });

  return (
    <div className="grid gap-4 lg:grid-cols-[1fr_320px]">
      <Card className="p-0">
        {list.isLoading && (
          <div className="p-4">
            <SkeletonList count={4} lines={1} />
          </div>
        )}
        {list.data?.length === 0 && <p className="p-4 text-sm text-zinc-500">Chưa có giao dịch trong tháng này.</p>}
        <ul className="divide-y">
          {list.data?.map((t) => (
            <li key={t.id} className="flex items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{t.description || t.categoryName}</p>
                <p className="text-xs text-zinc-500">
                  {formatDate(t.occurredOn)} · {t.categoryName} · <Badge>{SOURCE_LABEL[t.source]}</Badge>
                </p>
              </div>
              <span className={t.type === "INCOME" ? "text-sm font-semibold text-emerald-600" : "text-sm font-semibold"}>
                {t.type === "INCOME" ? "+" : "−"}
                {formatVnd(t.amount)}
              </span>
              <Button variant="danger" className="px-2" onClick={() => remove.mutate(t.id)} aria-label="Xóa">
                ✕
              </Button>
            </li>
          ))}
        </ul>
      </Card>
      <QuickTransactionForm today={today} />
    </div>
  );
}

function QuickTransactionForm({ today }: { today: string }) {
  const qc = useQueryClient();
  const categories = useCategories();
  const [type, setType] = useState<TransactionType>("EXPENSE");
  const [amount, setAmount] = useState(0);
  const [occurredOn, setOccurredOn] = useState(today);
  const [categoryCode, setCategoryCode] = useState("FOOD");
  const [description, setDescription] = useState("");

  const create = useMutation({
    mutationFn: moneyApi.createTransaction,
    meta: { successMessage: "Đã thêm giao dịch" },
    onSuccess: () => {
      setAmount(0);
      setDescription("");
      qc.invalidateQueries({ predicate: (q) => ["transactions", "summary", "budgets"].includes(q.queryKey[0] as string) });
    },
  });

  const options = (categories.data ?? []).filter((c) => (type === "INCOME" ? c.code === "INCOME" : c.code !== "INCOME"));

  return (
    <Card>
      <h3 className="mb-3 font-semibold">Ghi nhanh thu / chi</h3>
      <p className="mb-3 text-xs text-zinc-500">Mua đồ dùng nhiều món? Dùng trang &quot;Thêm giao dịch&quot; để đưa vào tủ đồ.</p>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          create.mutate({ type, amount, occurredOn, categoryCode: type === "INCOME" ? "INCOME" : categoryCode, description });
        }}
      >
        <div className="grid grid-cols-2 gap-2">
          {(["EXPENSE", "INCOME"] as const).map((t) => (
            <Button key={t} type="button" variant={type === t ? "primary" : "secondary"} onClick={() => setType(t)}>
              {t === "EXPENSE" ? "Chi" : "Thu"}
            </Button>
          ))}
        </div>
        <Field label="Số tiền (đ)">
          <MoneyInput value={amount} onChange={setAmount} required />
        </Field>
        <Field label="Ngày">
          <Input type="date" value={occurredOn} onChange={(e) => setOccurredOn(e.target.value)} required />
        </Field>
        {type === "EXPENSE" && (
          <Field label="Danh mục">
            <Select value={categoryCode} onChange={(e) => setCategoryCode(e.target.value)}>
              {options.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.name}
                </option>
              ))}
            </Select>
          </Field>
        )}
        <Field label="Ghi chú">
          <Input value={description} onChange={(e) => setDescription(e.target.value)} maxLength={300} />
        </Field>
        <ErrorText error={create.error} />
        <Button className="w-full" disabled={create.isPending || amount <= 0}>
          Lưu
        </Button>
      </form>
    </Card>
  );
}
