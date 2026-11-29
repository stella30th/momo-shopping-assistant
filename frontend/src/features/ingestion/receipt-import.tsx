"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { Button, Card, ErrorText, Field, Input } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatVnd } from "@/lib/format";
import { ingestionApi, type PurchaseResult, type ReceiptDraft, type ReceiptWarning } from "./api";
import { SPENDING_QUERIES } from "./manual-purchase-form";
import { emptyRow, PurchaseLinesEditor, PurchaseResultCard, rowFromDraft, rowsTotal, rowsValid, toPurchaseItems, type LineRow } from "./purchase-lines";

const WARNING_TEXT: Record<ReceiptWarning, string> = {
  AI_FAILED: "AI chưa đọc được ảnh này. Bạn có thể nhập tay các món bên dưới.",
  TOTAL_MISMATCH: "Tổng các món khác tổng trên hóa đơn (có thể do giảm giá, phí ship hoặc sót món). Hãy kiểm tra lại.",
  DATE_MISSING: "Không thấy ngày mua trên ảnh, đang dùng ngày hôm nay.",
  NO_ITEMS: "Không tìm thấy món hàng nào trên ảnh.",
};

export function ReceiptImport() {
  const qc = useQueryClient();
  const categories = useCategories();
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const [draft, setDraft] = useState<ReceiptDraft | null>(null);
  const [rows, setRows] = useState<LineRow[]>([]);
  const [purchasedOn, setPurchasedOn] = useState("");
  const [merchant, setMerchant] = useState("");
  const [result, setResult] = useState<PurchaseResult | null>(null);

  useEffect(() => {
    if (!file) return;
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  const parse = useMutation({
    mutationFn: ingestionApi.uploadReceipt,
    onSuccess: (d) => {
      setDraft(d);
      setRows(d.items.length ? d.items.map(rowFromDraft) : [emptyRow()]);
      setPurchasedOn(d.purchasedOn);
      setMerchant(d.merchant ?? "");
    },
  });

  const confirm = useMutation({
    mutationFn: () =>
      ingestionApi.confirmReceipt(draft!.receiptId, {
        purchasedOn,
        merchant: merchant || undefined,
        items: toPurchaseItems(rows, categories.data),
      }),
    onSuccess: (res) => {
      setResult(res);
      setDraft(null);
      setFile(null);
      setPreview(null);
      qc.invalidateQueries({ predicate: (q) => SPENDING_QUERIES.includes(q.queryKey[0] as string) });
    },
  });

  return (
    <div className="space-y-4">
      {!draft && (
        <Card className="space-y-3">
          <p className="text-sm text-zinc-600">Chụp hoặc chọn ảnh hóa đơn siêu thị, ảnh chụp màn hình đơn Shopee/TikTok Shop. AI sẽ đọc các món, bạn xem lại trước khi lưu.</p>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,image/heic,image/heif"
            capture="environment"
            onChange={(e) => {
              setResult(null);
              setFile(e.target.files?.[0] ?? null);
            }}
            className="block w-full text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-brand file:px-3 file:py-2 file:text-white"
          />
          {preview && (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={preview} alt="Ảnh hóa đơn" className="max-h-80 rounded-lg border object-contain" />
          )}
          <Button disabled={!file || parse.isPending} onClick={() => file && parse.mutate(file)}>
            {parse.isPending ? "AI đang đọc hóa đơn…" : "Đọc hóa đơn"}
          </Button>
          <ErrorText error={parse.error} />
        </Card>
      )}

      {draft && (
        <div className="grid gap-4 lg:grid-cols-[280px_1fr]">
          {preview && (
            <Card className="h-fit p-2 lg:sticky lg:top-4">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img src={preview} alt="Ảnh hóa đơn" className="w-full rounded-lg object-contain" />
            </Card>
          )}
          <Card className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold">Xem lại trước khi lưu</h2>
              <Button variant="ghost" onClick={() => setDraft(null)}>
                Chọn ảnh khác
              </Button>
            </div>
            {draft.warnings.map((w) => (
              <p key={w} className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-800">
                {WARNING_TEXT[w]}
              </p>
            ))}
            <div className="grid gap-3 sm:grid-cols-2">
              <Field label="Ngày mua">
                <Input type="date" value={purchasedOn} onChange={(e) => setPurchasedOn(e.target.value)} />
              </Field>
              <Field label="Nơi mua">
                <Input value={merchant} onChange={(e) => setMerchant(e.target.value)} maxLength={200} />
              </Field>
            </div>
            <PurchaseLinesEditor rows={rows} onChange={setRows} categories={categories.data} />
            <div className="flex flex-wrap items-center justify-end gap-3 text-sm">
              {draft.total !== null && <span className="text-zinc-500">Trên hóa đơn: {formatVnd(draft.total)}</span>}
              <span>
                Tổng các món: <b>{formatVnd(rowsTotal(rows))}</b>
              </span>
              <Button disabled={!rowsValid(rows) || confirm.isPending} onClick={() => confirm.mutate()}>
                Lưu hóa đơn
              </Button>
            </div>
            <ErrorText error={confirm.error} />
          </Card>
        </div>
      )}

      {result && <PurchaseResultCard result={result} />}
    </div>
  );
}
