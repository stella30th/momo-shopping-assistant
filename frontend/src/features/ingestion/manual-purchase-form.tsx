"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button, Card, ErrorText, Field, Input } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatVnd } from "@/lib/format";
import { ingestionApi, type PurchaseResult } from "./api";
import { emptyRow, PurchaseLinesEditor, PurchaseResultCard, rowsTotal, rowsValid, toPurchaseItems, type LineRow } from "./purchase-lines";

export const SPENDING_QUERIES = ["transactions", "summary", "budgets", "inventory", "product"];

export function ManualPurchaseForm({ today }: { today: string }) {
  const qc = useQueryClient();
  const categories = useCategories();
  const [purchasedOn, setPurchasedOn] = useState(today);
  const [merchant, setMerchant] = useState("");
  const [rows, setRows] = useState<LineRow[]>([emptyRow()]);
  const [result, setResult] = useState<PurchaseResult | null>(null);

  const save = useMutation({
    mutationFn: ingestionApi.savePurchase,
    meta: { successMessage: "Đã lưu giao dịch" },
    onSuccess: (res) => {
      setResult(res);
      setRows([emptyRow()]);
      qc.invalidateQueries({ predicate: (q) => SPENDING_QUERIES.includes(q.queryKey[0] as string) });
    },
  });

  return (
    <div className="space-y-4">
      <Card className="space-y-4">
        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Ngày mua">
            <Input type="date" value={purchasedOn} onChange={(e) => setPurchasedOn(e.target.value)} required />
          </Field>
          <Field label="Nơi mua (tùy chọn)">
            <Input value={merchant} onChange={(e) => setMerchant(e.target.value)} placeholder="Co.opmart, Shopee…" maxLength={200} />
          </Field>
        </div>
        <PurchaseLinesEditor rows={rows} onChange={setRows} categories={categories.data} />
        <div className="flex items-center justify-end gap-3">
          <span className="text-sm">
            Tổng: <b>{formatVnd(rowsTotal(rows))}</b>
          </span>
          <Button
            disabled={!rowsValid(rows) || save.isPending}
            onClick={() => save.mutate({ purchasedOn, merchant: merchant || undefined, items: toPurchaseItems(rows, categories.data) })}
          >
            Lưu giao dịch
          </Button>
        </div>
        <ErrorText error={save.error} />
      </Card>
      {result && <PurchaseResultCard result={result} />}
    </div>
  );
}
