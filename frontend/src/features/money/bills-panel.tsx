"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button, Card, ErrorText, Field, Input, MoneyInput, Select } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { moneyApi } from "./api";

export function BillsPanel() {
  const qc = useQueryClient();
  const bills = useQuery({ queryKey: ["bills"], queryFn: moneyApi.bills });
  const remove = useMutation({ mutationFn: moneyApi.deleteBill, meta: { successMessage: "Đã xóa khoản cố định" }, onSuccess: () => qc.invalidateQueries({ queryKey: ["bills"] }) });
  const total = (bills.data ?? []).filter((b) => b.active).reduce((s, b) => s + b.amount, 0);

  return (
    <div className="grid gap-4 lg:grid-cols-[1fr_320px]">
      <Card className="p-0">
        <div className="flex justify-between border-b px-4 py-3 text-sm">
          <span className="text-zinc-500">Tổng mỗi tháng</span>
          <span className="font-semibold">{formatVnd(total)}</span>
        </div>
        {bills.data?.length === 0 && <p className="p-4 text-sm text-zinc-500">Chưa có khoản cố định nào.</p>}
        <ul className="divide-y">
          {bills.data?.map((b) => (
            <li key={b.id} className="flex items-center gap-3 px-4 py-3">
              <div className="flex-1">
                <p className="text-sm font-medium">{b.name}</p>
                <p className="text-xs text-zinc-500">
                  Ngày {b.dayOfMonth} hằng tháng · kỳ tới {formatDate(b.nextDueOn)} · {b.categoryName}
                </p>
              </div>
              <span className="text-sm font-semibold">{formatVnd(b.amount)}</span>
              <Button variant="danger" className="px-2" onClick={() => remove.mutate(b.id)} aria-label="Xóa">
                ✕
              </Button>
            </li>
          ))}
        </ul>
      </Card>
      <BillForm />
    </div>
  );
}

function BillForm() {
  const qc = useQueryClient();
  const categories = useCategories();
  const [name, setName] = useState("");
  const [amount, setAmount] = useState(0);
  const [dayOfMonth, setDayOfMonth] = useState(5);
  const [categoryCode, setCategoryCode] = useState("HOUSING");
  const create = useMutation({
    mutationFn: moneyApi.createBill,
    meta: { successMessage: "Đã thêm khoản cố định" },
    onSuccess: () => {
      setName("");
      setAmount(0);
      qc.invalidateQueries({ queryKey: ["bills"] });
    },
  });

  return (
    <Card>
      <h3 className="mb-3 font-semibold">Thêm khoản cố định</h3>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          create.mutate({ name, amount, dayOfMonth, categoryCode });
        }}
      >
        <Field label="Tên">
          <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Tiền nhà" required maxLength={100} />
        </Field>
        <Field label="Số tiền (đ)">
          <MoneyInput value={amount} onChange={setAmount} required />
        </Field>
        <Field label="Ngày trong tháng">
          <Input type="number" min={1} max={31} value={dayOfMonth} onChange={(e) => setDayOfMonth(Number(e.target.value))} />
        </Field>
        <Field label="Danh mục">
          <Select value={categoryCode} onChange={(e) => setCategoryCode(e.target.value)}>
            {(categories.data ?? [])
              .filter((c) => !c.consumable && c.code !== "INCOME")
              .map((c) => (
                <option key={c.code} value={c.code}>
                  {c.name}
                </option>
              ))}
          </Select>
        </Field>
        <ErrorText error={create.error} />
        <Button className="w-full" disabled={create.isPending || amount <= 0 || !name}>
          Lưu
        </Button>
      </form>
    </Card>
  );
}
