"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Button, Card, ErrorText, Field, Input } from "@/components/ui";
import { useCategories } from "@/features/categories/api";
import { formatDate, formatVnd } from "@/lib/format";
import { ingestionApi, MAX_RECEIPT_PHOTOS, type PriceAdjustment, type PurchaseResult, type ReceiptDraft, type ReceiptWarning } from "./api";
import { SPENDING_QUERIES } from "./manual-purchase-form";
import { emptyRow, PurchaseLinesEditor, PurchaseResultCard, rowFromDraft, rowsTotal, rowsValid, toPurchaseItems, type LineRow } from "./purchase-lines";

const WARNING_TEXT: Record<ReceiptWarning, string> = {
  AI_FAILED: "AI chưa đọc được ảnh này. Bạn có thể nhập tay các món bên dưới.",
  TOTAL_MISMATCH: "Tổng các món chênh nhiều so với tổng trên hóa đơn (có thể sót món hoặc đọc sai). Hãy kiểm tra lại.",
  DATE_MISSING: "Không thấy ngày mua trên ảnh, đang dùng ngày hôm nay.",
  DATE_YEAR_GUESSED: "Ảnh không ghi năm mua, đã chọn lần gần nhất trước hôm nay. Hãy kiểm tra lại ngày mua.",
  OVERLAP_REMOVED: "Đã bỏ các món bị chụp lặp ở chỗ nối giữa các ảnh (tổng tiền trên hóa đơn xác nhận điều này).",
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
  // Several photos of one long receipt, top first (each phone capture adds one).
  const [files, setFiles] = useState<File[]>([]);
  const [previews, setPreviews] = useState<string[]>([]);
  const [draft, setDraft] = useState<ReceiptDraft | null>(null);
  const [rows, setRows] = useState<LineRow[]>([]);
  const [purchasedOn, setPurchasedOn] = useState("");
  const [merchant, setMerchant] = useState("");
  const [result, setResult] = useState<PurchaseResult | null>(null);
  const [replaceBankRow, setReplaceBankRow] = useState(true);
  const [usePrinted, setUsePrinted] = useState(false);
  const [cameraOpen, setCameraOpen] = useState(false);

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

  const addPhotos = (picked: File[]) => {
    setResult(null);
    setFiles((prev) => [...prev, ...picked].slice(0, MAX_RECEIPT_PHOTOS));
  };

  useEffect(() => {
    const urls = files.map((f) => URL.createObjectURL(f));
    setPreviews(urls);
    return () => urls.forEach((u) => URL.revokeObjectURL(u));
  }, [files]);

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
    meta: { successMessage: "Đã lưu hóa đơn" },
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
      setFiles([]);
      qc.invalidateQueries({ predicate: (q) => SPENDING_QUERIES.includes(q.queryKey[0] as string) });
    },
  });

  return (
    <div className="space-y-4">
      {!draft && (
        <Card className="space-y-3">
          <p className="text-sm text-zinc-600">Chụp hoặc chọn ảnh hóa đơn siêu thị, ảnh chụp màn hình đơn Shopee/TikTok Shop. AI sẽ đọc các món, bạn xem lại trước khi lưu.</p>
          <p className="text-xs text-zinc-500">
            Hóa đơn dài không chụp vừa một ảnh? Chụp từng đoạn từ trên xuống rồi thêm lần lượt (tối đa {MAX_RECEIPT_PHOTOS} ảnh), AI sẽ
            ghép thành một hóa đơn.
          </p>
          {files.length < MAX_RECEIPT_PHOTOS && (
            <div className="flex flex-wrap gap-2">
              <Button onClick={() => setCameraOpen(true)}>📷 {files.length ? "Chụp thêm đoạn tiếp" : "Chụp ảnh"}</Button>
              <PhotoPicker label={files.length ? "Thêm ảnh có sẵn" : "Chọn ảnh có sẵn"} onPick={addPhotos} />
            </div>
          )}
          {cameraOpen && <CameraCapture onClose={() => setCameraOpen(false)} onCapture={(file) => addPhotos([file])} />}
          {previews.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {previews.map((url, i) => (
                <div key={url} className="relative">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img src={url} alt={`Ảnh hóa đơn ${i + 1}`} className="h-40 rounded-lg border object-contain" />
                  {previews.length > 1 && (
                    <span className="absolute left-1 top-1 rounded bg-black/60 px-1.5 text-xs text-white">{i + 1}</span>
                  )}
                  <button
                    type="button"
                    aria-label={`Bỏ ảnh ${i + 1}`}
                    onClick={() => setFiles((prev) => prev.filter((_, j) => j !== i))}
                    className="absolute right-1 top-1 rounded-full bg-black/60 px-1.5 text-xs text-white"
                  >
                    ✕
                  </button>
                </div>
              ))}
            </div>
          )}
          <Button disabled={files.length === 0 || parse.isPending} onClick={() => parse.mutate(files)}>
            {parse.isPending ? "AI đang đọc hóa đơn…" : "Đọc hóa đơn"}
          </Button>
          <ErrorText error={parse.error} />
        </Card>
      )}

      {draft && (
        <div className="grid gap-4 lg:grid-cols-[280px_1fr]">
          {previews.length > 0 && (
            <Card className="h-fit max-h-[80vh] space-y-2 overflow-y-auto p-2 lg:sticky lg:top-4">
              {previews.map((url, i) => (
                // eslint-disable-next-line @next/next/no-img-element
                <img key={url} src={url} alt={`Ảnh hóa đơn ${i + 1}`} className="w-full rounded-lg object-contain" />
              ))}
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

function CameraCapture({ onClose, onCapture }: { onClose: () => void; onCapture: (file: File) => void }) {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [ready, setReady] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    let stream: MediaStream | undefined;

    if (!navigator.mediaDevices?.getUserMedia) {
      // Camera access requires a supported browser and a secure context (HTTPS or localhost).
      return;
    }

    navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" }, audio: false })
      .then((opened) => {
        if (!active) {
          opened.getTracks().forEach((track) => track.stop());
          return;
        }
        stream = opened;
        if (videoRef.current) videoRef.current.srcObject = opened;
      })
      .catch(() => {
        if (active) setError("Không mở được camera. Hãy cho phép truy cập camera trong trình duyệt rồi thử lại.");
      });

    return () => {
      active = false;
      stream?.getTracks().forEach((track) => track.stop());
    };
  }, []);

  const takePhoto = () => {
    const video = videoRef.current;
    if (!video?.videoWidth || !video.videoHeight) return;
    const canvas = document.createElement("canvas");
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    canvas.getContext("2d")?.drawImage(video, 0, 0);
    canvas.toBlob((blob) => {
      if (!blob) {
        setError("Không chụp được ảnh. Hãy thử lại.");
        return;
      }
      onCapture(new File([blob], `hoa-don-${Date.now()}.jpg`, { type: "image/jpeg" }));
      onClose();
    }, "image/jpeg", 0.9);
  };

  return (
    <div role="dialog" aria-modal="true" aria-label="Chụp ảnh hóa đơn" className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
      <div className="w-full max-w-2xl space-y-3 rounded-xl bg-white p-4">
        <div className="flex items-center justify-between gap-3">
          <h2 className="font-semibold">Chụp ảnh hóa đơn</h2>
          <Button variant="ghost" onClick={onClose}>Đóng</Button>
        </div>
        {!navigator.mediaDevices?.getUserMedia ? (
          <p role="alert" className="text-sm text-red-700">Trình duyệt chưa hỗ trợ camera hoặc trang chưa dùng HTTPS. Hãy mở trang qua HTTPS hoặc localhost.</p>
        ) : (
          <video ref={videoRef} autoPlay playsInline muted onLoadedMetadata={() => setReady(true)} className="max-h-[70vh] w-full rounded-lg bg-black object-contain" />
        )}
        {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
        <Button disabled={!ready || !!error} onClick={takePhoto}>Chụp ảnh</Button>
      </div>
    </div>
  );
}

/** A button-looking label around a visually hidden file input (works with taps on phones). */
function PhotoPicker({ label, onPick }: { label: string; onPick: (files: File[]) => void }) {
  return (
    <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg bg-brand px-3 py-2 text-sm font-medium text-white hover:opacity-90">
      <span aria-hidden>🖼️</span>
      {label}
      <input
        type="file"
        accept="image/*"
        multiple
        className="sr-only"
        onChange={(e) => {
          const picked = Array.from(e.target.files ?? []);
          e.target.value = ""; // picking the same photo again must still fire onChange
          if (picked.length) onPick(picked);
        }}
      />
    </label>
  );
}
