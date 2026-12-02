"use client";

import Link from "next/link";
import { Badge, Button, Card, Field, Input, OptionalMoneyInput, Select } from "@/components/ui";
import type { Category } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import type { DraftLine, PurchaseLineInput, PurchaseResult } from "./api";

export type LineRow = {
  key: number;
  name: string;
  categoryCode: string;
  quantity: number;
  /** null = not filled in yet; 0 is valid (a free gift line, e.g. buy one get one). */
  unitPrice: number | null;
  sizeValue: string;
  sizeUnit: string;
  expiryDate: string;
  suggestedCycleDays: number | null;
  /** Receipt only: name as printed and the cupboard product it matched. */
  rawName?: string;
  matchedProductName?: string | null;
  matchedCycleDays?: number | null;
  /** Receipt only: price as printed before tax/fees were spread into the line. */
  originalUnitPrice?: number | null;
  /** Receipt only: price including the spread tax/fees, to switch back to. */
  paidUnitPrice?: number | null;
};

let nextKey = 1;

export const emptyRow = (): LineRow => ({
  key: nextKey++,
  name: "",
  categoryCode: "PERSONAL_CARE",
  quantity: 1,
  unitPrice: null,
  sizeValue: "",
  sizeUnit: "ml",
  expiryDate: "",
  suggestedCycleDays: null,
});

export const rowFromDraft = (d: DraftLine): LineRow => ({
  key: nextKey++,
  name: d.name,
  categoryCode: d.categoryCode,
  quantity: d.quantity,
  unitPrice: d.unitPrice,
  sizeValue: d.sizeValue ? String(d.sizeValue) : "",
  sizeUnit: d.sizeUnit ?? "ml",
  expiryDate: d.expiryDate ?? "",
  suggestedCycleDays: d.suggestedCycleDays,
  rawName: d.rawName,
  matchedProductName: d.matchedProductName,
  matchedCycleDays: d.matchedCycleDays,
  originalUnitPrice: d.originalUnitPrice,
  paidUnitPrice: d.originalUnitPrice !== null ? d.unitPrice : null,
});

export const isConsumable = (categories: Category[] | undefined, code: string) =>
  categories?.find((c) => c.code === code)?.consumable ?? false;

export function toPurchaseItems(rows: LineRow[], categories: Category[] | undefined): PurchaseLineInput[] {
  return rows.map((r) => {
    const consumable = isConsumable(categories, r.categoryCode);
    const withSize = consumable && Number(r.sizeValue) > 0;
    return {
      name: r.name.trim(),
      categoryCode: r.categoryCode,
      quantity: r.quantity,
      unitPrice: r.unitPrice ?? 0,
      sizeValue: withSize ? Number(r.sizeValue) : null,
      sizeUnit: withSize ? r.sizeUnit : null,
      expiryDate: consumable && r.expiryDate ? r.expiryDate : null,
      suggestedCycleDays: consumable ? r.suggestedCycleDays : null,
    };
  });
}

export const rowsValid = (rows: LineRow[]) =>
  rows.length > 0 && rows.every((r) => r.name.trim() && r.quantity > 0 && r.unitPrice !== null);
export const rowsTotal = (rows: LineRow[]) => rows.reduce((s, r) => s + (r.unitPrice ?? 0) * r.quantity, 0);

/** Editable list of purchase lines, shared by manual entry and receipt review. */
export function PurchaseLinesEditor({
  rows,
  onChange,
  categories,
}: {
  rows: LineRow[];
  onChange: (rows: LineRow[]) => void;
  categories: Category[] | undefined;
}) {
  const update = (key: number, patch: Partial<LineRow>) => onChange(rows.map((r) => (r.key === key ? { ...r, ...patch } : r)));

  return (
    <div className="space-y-3">
      {rows.map((r, idx) => {
        const consumable = isConsumable(categories, r.categoryCode);
        const matched = r.matchedProductName && r.name === r.matchedProductName;
        return (
          <div key={r.key} className="rounded-xl border border-zinc-200 p-3">
            <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap items-center gap-2 text-xs">
                <span className="font-medium text-zinc-500">Món {idx + 1}</span>
                {r.rawName && r.rawName !== r.name && <span className="text-zinc-400">Trên hóa đơn: “{r.rawName}”</span>}
                {matched && <Badge color="green">Khớp món trong tủ · chu kỳ {r.matchedCycleDays} ngày</Badge>}
                {r.matchedProductName && !matched && (
                  <button type="button" className="text-brand underline" onClick={() => update(r.key, { name: r.matchedProductName! })}>
                    Gộp với “{r.matchedProductName}”
                  </button>
                )}
                {consumable && !r.matchedProductName && r.suggestedCycleDays && <Badge color="brand">Món mới · dùng khoảng {r.suggestedCycleDays} ngày</Badge>}
              </div>
              {rows.length > 1 && (
                <Button type="button" variant="danger" className="px-2 py-1" onClick={() => onChange(rows.filter((x) => x.key !== r.key))}>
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
                  {(categories ?? [])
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
                <Input type="number" min={1} max={1000} value={r.quantity} onChange={(e) => update(r.key, { quantity: Number(e.target.value) })} />
              </Field>
              <Field label="Đơn giá (đ)" className="sm:col-span-2">
                <OptionalMoneyInput value={r.unitPrice} onChange={(v) => update(r.key, { unitPrice: v })} placeholder="Bắt buộc (nhập 0 nếu là hàng tặng)" />
                {r.unitPrice === null && <span className="mt-1 block text-xs text-red-600">Nhập đơn giá, hàng tặng thì nhập 0</span>}
                {r.unitPrice === 0 && (
                  <span className="mt-1 block text-xs text-zinc-500">
                    Hàng tặng / khuyến mãi: không tính vào chi tiêu{consumable ? ", vẫn được thêm vào tủ đồ" : ""}.
                  </span>
                )}
                {r.unitPrice !== null && r.unitPrice > 0 && r.originalUnitPrice != null && r.originalUnitPrice !== r.unitPrice && (
                  <span className="mt-1 block text-xs text-zinc-500">Giá in trên hóa đơn: {formatVnd(r.originalUnitPrice)}</span>
                )}
              </Field>
              {consumable && (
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
        );
      })}
      <Button type="button" variant="secondary" onClick={() => onChange([...rows, emptyRow()])}>
        + Thêm món
      </Button>
    </div>
  );
}

export function PurchaseResultCard({ result }: { result: PurchaseResult }) {
  return (
    <Card className="border-emerald-200 bg-emerald-50/50">
      <h3 className="font-semibold">
        {result.transactionCount > 0
          ? `Đã lưu ${result.transactionCount} khoản · ${formatVnd(result.totalAmount)}`
          : "Đã ghi nhận hàng tặng, không có khoản chi nào"}
      </h3>
      <ul className="mt-3 space-y-2 text-sm">
        {result.lines.map((l, i) => (
          <li key={`${l.name}-${i}`} className="flex flex-wrap items-center gap-2">
            <span className="font-medium">{l.name}</span>
            {l.amount === 0 && <Badge>Hàng tặng · 0đ</Badge>}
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
