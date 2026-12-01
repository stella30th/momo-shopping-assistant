"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { Button, Card, ErrorText, Field, Input } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { ingestionApi, type PriceAdjustment, type PurchaseResult, type ReceiptDraft, type ReceiptWarning } from "./api";
import { SPENDING_QUERIES } from "./manual-purchase-form";
import { emptyRow, PurchaseLinesEditor, PurchaseResultCard, rowFromDraft, rowsTotal, rowsValid, toPurchaseItems, type LineRow } from "./purchase-lines";

const WARNING_TEXT: Record<ReceiptWarning, string> = {
  AI_FAILED: "AI chưa đọc được ảnh này. Bạn có thể nhập tay các món bên dưới.",
  TOTAL_MISMATCH: "Tổng các món chênh nhiều so với tổng trên hóa đơn (có thể sót món hoặc đọc sai). Hãy kiểm tra lại.",
  DATE_MISSING: "Không thấy ngày mua trên ảnh, đang dùng ngày hôm nay.",
  NO_ITEMS: "Không tìm thấy món hàng nào trên ảnh.",
  POSSIBLE_DUPLICATE: "Hóa đơn này có vẻ đã được lưu trước đó.",
};

/** Mirrors PaymentMatching on the server: within 1.000đ and 3 days. */
const DAY_MS = 86_400_000;
function samePayment(date: string, amount: number, otherDate: string, otherAmount: number) {
  return Math.abs(amount - otherAmount) <= 1_000 && Math.abs(Date.parse(date) - Date.parse(otherDate)) <= 3 * DAY_MS;
}

const signedVnd =(n: number) => (n >= 0 ? "+" : "−") + formatVnd(Math.abs(n));

function adjustmentText(a: PriceAdjustment, total: number | null) {
  const paid = total !== null ? ` để tổng khớp số tiền đã trả ${formatVnd(total)}` : "";
  return a.vatPercent !== null
    ? `Giá trên hóa đơn chưa gồm thuế. Đã cộng VAT ${a.vatPercent}% (${signedVnd(a.difference)}) vào giá từng món${paid}.`
    : `Đã phân bổ chênh lệch ${signedVnd(a.difference)} (thuế, phí ship hoặc giảm giá) vào giá từng món theo tỷ lệ${paid}.`;
}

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
  const [replaceBankRow, setReplaceBankRow] = useState(true);
  const [usePrinted, setUsePrinted] = useState(false);

  /** Switch every adjusted line between the price paid (incl. tax/fees) and the price as printed. */
  const togglePrinted = () => {
    const printed = !usePrinted;
    setRows(
      rows.map((r) =>
        r.originalUnitPrice != null && r.paidUnitPrice != null
          ? { ...r, unitPrice: printed ? r.originalUnitPrice : r.paidUnitPrice }
          : r,
      ),
    );
    setUsePrinted(printed);
  };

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
      setReplaceBankRow(true);
      setUsePrinted(false);
    },
  });

  // The date or prices may be edited after the match was found; only replace the bank row while it still fits.
  const bank = draft?.bankMatch;
  const bankStillMatches =
    !!bank &&
    !!purchasedOn &&
    (samePayment(purchasedOn, rowsTotal(rows), bank.occurredOn, bank.amount) ||
      (draft?.total != null && samePayment(purchasedOn, draft.total, bank.occurredOn, bank.amount)));

  const confirm = useMutation({
    mutationFn: () =>
      ingestionApi.confirmReceipt(
        draft!.receiptId,
        {
          purchasedOn,
          merchant: merchant || undefined,
          items: toPurchaseItems(rows, categories.data),
        },
        bank && bankStillMatches && replaceBankRow ? bank.transactionId : undefined,
      ),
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
                {w === "POSSIBLE_DUPLICATE" && draft.duplicateOf && (
                  <>
                    {" "}
                    Đã có hóa đơn {draft.duplicateOf.merchant ?? ""} ngày {formatDate(draft.duplicateOf.purchasedOn)} cùng tổng tiền. Nếu
                    đây là lần mua khác, bạn vẫn có thể lưu.
                  </>
                )}
              </p>
            ))}
            {draft.adjustment && (
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-sky-50 px-3 py-2 text-sm text-sky-900">
                <span>{usePrinted ? "Đang dùng giá in trên hóa đơn (chưa gồm thuế/phí)." : adjustmentText(draft.adjustment, draft.total)}</span>
                <Button variant="ghost" className="px-2 py-1 text-sky-900" onClick={togglePrinted}>
                  {usePrinted ? "Cộng lại thuế/phí" : "Dùng giá in trên hóa đơn"}
                </Button>
              </div>
            )}
            {draft.bankMatch && (
              <label className="flex items-start gap-2 rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">
                <input
                  type="checkbox"
                  className="mt-1"
                  disabled={!bankStillMatches}
                  checked={bankStillMatches && replaceBankRow}
                  onChange={(e) => setReplaceBankRow(e.target.checked)}
                />
                <span>
                  Sao kê đã có khoản <b>{draft.bankMatch.description ?? "thanh toán"}</b> −{formatVnd(draft.bankMatch.amount)} ngày{" "}
                  {formatDate(draft.bankMatch.occurredOn)}
                  {bankStillMatches
                    ? ", có vẻ chính là lần thanh toán này. Thay khoản đó bằng các món trong hóa đơn để không bị tính 2 lần."
                    : ". Ngày hoặc số tiền bạn vừa sửa không còn khớp khoản này nên sẽ giữ nguyên khoản sao kê."}
                </span>
              </label>
            )}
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
