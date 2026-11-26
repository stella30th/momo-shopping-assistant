"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { Badge, Button, Card, ErrorText, Field, Input, MoneyInput, Select } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { ingestionApi, type PurchaseResult } from "./api";

type Row = {
  key: number;
  name: string;
  categoryCode: string;
  quantity: number;
  unitPrice: number;
  sizeValue: string;
  sizeUnit: string;
  expiryDate: string;
};

let nextKey = 1;
const emptyRow = (): Row => ({
  key: nextKey++,
  name: "",
  categoryCode: "PERSONAL_CARE",
  quantity: 1,
  unitPrice: 0,
  sizeValue: "",
  sizeUnit: "ml",
  expiryDate: "",
});

export function ManualPurchaseForm({ today }: { today: string }) {
  const qc = useQueryClient();
  const categories = useCategories();
  const [purchasedOn, setPurchasedOn] = useState(today);
  const [merchant, setMerchant] = useState("");
  const [rows, setRows] = useState<Row[]>([emptyRow()]);
  const [result, setResult] = useState<PurchaseResult | null>(null);

  const save = useMutation({
    mutationFn: ingestionApi.savePurchase,
    onSuccess: (res) => {
      setResult(res);
      setRows([emptyRow()]);
      qc.invalidateQueries({ predicate: (q) => ["transactions", "summary", "budgets", "inventory", "product"].includes(q.queryKey[0] as string) });
    },
  });

  const update = (key: number, patch: Partial<Row>) => setRows((rs) => rs.map((r) => (r.key === key ? { ...r, ...patch } : r)));
  const consumable = (code: string) => categories.data?.find((c) => c.code === code)?.consumable ?? false;
  const total = rows.reduce((s, r) => s + r.unitPrice * r.quantity, 0);
  const valid = rows.length > 0 && rows.every((r) => r.name.trim() && r.quantity > 0);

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

        <div className="space-y-3">
          {rows.map((r, idx) => (
            <div key={r.key} className="rounded-xl border border-zinc-200 p-3">
              <div className="mb-2 flex items-center justify-between">
                <span className="text-xs font-medium text-zinc-500">Món {idx + 1}</span>
                {rows.length > 1 && (
                  <Button type="button" variant="danger" className="px-2 py-1" onClick={() => setRows((rs) => rs.filter((x) => x.key !== r.key))}>
                    Xóa
                  </Button>
                )}
              </div>
              <div className="grid gap-2 sm:grid-cols-6">
                <Field label="Tên món" className="sm:col-span-3">
                  <Input value={r.name} onChange={(e) => update(r.key, { name: e.target.value })} placeholder="Dầu gội Clear 650ml" />
                </Field>
                <Field label="Danh mục" className="sm:col-span-3">
                  <Select value={r.categoryCode} onChange={(e) => update(r.key, { categoryCode: e.target.value })}>
                    {(categories.data ?? [])
                      .filter((c) => c.code !== "INCOME")
                      .map((c) => (
                        <option key={c.code} value={c.code}>
                          {c.name}
                          {c.consumable ? " · vào tủ đồ" : ""}
                        </option>
                      ))}
                  </Select>
                </Field>
                <Field label="Số lượng">
                  <Input type="number" min={1} value={r.quantity} onChange={(e) => update(r.key, { quantity: Number(e.target.value) })} />
                </Field>
                <Field label="Đơn giá (đ)" className="sm:col-span-2">
                  <MoneyInput value={r.unitPrice} onChange={(v) => update(r.key, { unitPrice: v })} />
                </Field>
                {consumable(r.categoryCode) && (
                  <>
                    <Field label="Dung tích">
                      <Input inputMode="decimal" value={r.sizeValue} onChange={(e) => update(r.key, { sizeValue: e.target.value })} placeholder="650" />
                    </Field>
                    <Field label="Đơn vị">
                      <Select value={r.sizeUnit} onChange={(e) => update(r.key, { sizeUnit: e.target.value })}>
                        {["ml", "l", "g", "kg", "pcs"].map((u) => (
                          <option key={u}>{u}</option>
                        ))}
                      </Select>
                    </Field>
                    <Field label="Hạn dùng">
                      <Input type="date" value={r.expiryDate} onChange={(e) => update(r.key, { expiryDate: e.target.value })} />
                    </Field>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2">
          <Button type="button" variant="secondary" onClick={() => setRows((rs) => [...rs, emptyRow()])}>
            + Thêm món
          </Button>
          <div className="flex items-center gap-3">
            <span className="text-sm">
              Tổng: <b>{formatVnd(total)}</b>
            </span>
            <Button
              disabled={!valid || save.isPending}
              onClick={() =>
                save.mutate({
                  purchasedOn,
                  merchant: merchant || undefined,
                  items: rows.map((r) => {
                    const withSize = consumable(r.categoryCode) && Number(r.sizeValue) > 0;
                    return {
                      name: r.name.trim(),
                      categoryCode: r.categoryCode,
                      quantity: r.quantity,
                      unitPrice: r.unitPrice,
                      sizeValue: withSize ? Number(r.sizeValue) : null,
                      sizeUnit: withSize ? r.sizeUnit : null,
                      expiryDate: consumable(r.categoryCode) && r.expiryDate ? r.expiryDate : null,
                    };
                  }),
                })
              }
            >
              Lưu giao dịch
            </Button>
          </div>
        </div>
        <ErrorText error={save.error} />
      </Card>

      {result && <PurchaseResultCard result={result} />}
    </div>
  );
}

function PurchaseResultCard({ result }: { result: PurchaseResult }) {
  return (
    <Card className="border-emerald-200 bg-emerald-50/50">
      <h3 className="font-semibold">Đã lưu {result.transactionCount} khoản · {formatVnd(result.totalAmount)}</h3>
      <ul className="mt-3 space-y-2 text-sm">
        {result.lines.map((l) => (
          <li key={l.transactionId} className="flex flex-wrap items-center gap-2">
            <span className="font-medium">{l.name}</span>
            {l.inventoryItemId === null ? (
              <Badge>Không vào tủ đồ</Badge>
            ) : (
              <>
                {l.newProduct ? (
                  <Badge color="brand">Món mới · chu kỳ ước lượng {l.cycleDays} ngày</Badge>
                ) : l.learning === "ACCEPTED" ? (
                  <Badge color="green">
                    Đã học chu kỳ: {l.previousCycleDays} → {l.cycleDays} ngày
                  </Badge>
                ) : l.learning === "TOO_EARLY" ? (
                  <Badge color="amber">Mua sớm — xếp hàng sau món đang dùng</Badge>
                ) : (
                  <Badge>Giữ chu kỳ {l.cycleDays} ngày</Badge>
                )}
                {l.predictedRunoutOn && <span className="text-zinc-500">dự kiến hết {formatDate(l.predictedRunoutOn)}</span>}
                {l.productId && (
                  <Link href={`/inventory/${l.productId}`} className="text-brand underline">
                    Xem
                  </Link>
                )}
              </>
            )}
          </li>
        ))}
      </ul>
    </Card>
  );
}
