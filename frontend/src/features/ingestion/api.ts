import { api } from "@/lib/api";
import type { CycleSource } from "@/features/inventory/api";

export type PurchaseLineInput = {
  name: string;
  categoryCode: string;
  quantity: number;
  unitPrice: number;
  sizeValue?: number | null;
  sizeUnit?: string | null;
  expiryDate?: string | null;
  suggestedCycleDays?: number | null;
};

export type PurchaseInput = { purchasedOn: string; merchant?: string; items: PurchaseLineInput[] };

export type LineResult = {
  name: string;
  amount: number;
  /** null for a free (0đ) line: no money moved, so there is no transaction. */
  transactionId: number | null;
  inventoryItemId: number | null;
  productId: number | null;
  newProduct: boolean;
  previousCycleDays: number | null;
  cycleDays: number | null;
  cycleSource: CycleSource | null;
  learning: "ACCEPTED" | "TOO_EARLY" | "TOO_LATE" | null;
  predictedRunoutOn: string | null;
};

export type PurchaseResult = { totalAmount: number; transactionCount: number; lines: LineResult[] };

export type DraftLine = {
  rawName: string;
  name: string;
  categoryCode: string;
  quantity: number;
  unitPrice: number;
  sizeValue: number | null;
  sizeUnit: string | null;
  expiryDate: string | null;
  suggestedCycleDays: number | null;
  matchedProductId: number | null;
  matchedProductName: string | null;
  matchedCycleDays: number | null;
  /** Price as printed when tax/fees were spread into this line. */
  originalUnitPrice: number | null;
};

export type ReceiptWarning =
  | "AI_FAILED"
  | "TOTAL_MISMATCH"
  | "DATE_MISSING"
  | "DATE_YEAR_GUESSED"
  | "OVERLAP_REMOVED"
  | "NO_ITEMS"
  | "POSSIBLE_DUPLICATE";

/** Photos of one long receipt (backend ReceiptService.MAX_PHOTOS). */
export const MAX_RECEIPT_PHOTOS = 4;

export type PriceAdjustment = { linesTotalBefore: number; difference: number; vatPercent: number | null };
export type BankMatch = { transactionId: number; occurredOn: string; amount: number; description: string | null };
export type DuplicateReceipt = { receiptId: number; purchasedOn: string; merchant: string | null };

export type ReceiptDraft = {
  receiptId: number;
  merchant: string | null;
  purchasedOn: string;
  total: number | null;
  linesTotal: number;
  items: DraftLine[];
  warnings: ReceiptWarning[];
  adjustment: PriceAdjustment | null;
  bankMatch: BankMatch | null;
  duplicateOf: DuplicateReceipt | null;
};

export type ColumnMapping = {
  dateColumn: number | null;
  descriptionColumn: number | null;
  amountColumn: number | null;
  debitColumn: number | null;
  creditColumn: number | null;
  amountSign: "NEGATIVE_IS_EXPENSE" | "ALL_EXPENSE" | null;
};

export type CsvPreview = { delimiter: string; headerRow: number; rows: string[][]; suggested: ColumnMapping };

export type NormalizedRow = {
  index: number;
  occurredOn: string | null;
  type: "INCOME" | "EXPENSE" | null;
  amount: number | null;
  description: string | null;
  categoryCode: string | null;
  duplicate: boolean;
  error: string | null;
  /** Saved receipt that is this same payment; importing the row would count it twice. */
  receiptMatch: { receiptId: number; merchant: string | null; purchasedOn: string; amount: number } | null;
};

export type ImportRow = { occurredOn: string; type: "INCOME" | "EXPENSE"; amount: number; description: string | null; categoryCode: string };
export type ImportResult = { imported: number; skippedDuplicates: number; totalIncome: number; totalExpense: number };

const upload = (file: File) => {
  const form = new FormData();
  form.append("file", file);
  return form;
};

export const ingestionApi = {
  savePurchase: (body: PurchaseInput) => api<PurchaseResult>("/purchases", { method: "POST", body: JSON.stringify(body) }),

  /** One photo, or several photos of one long receipt in order (top first). */
  uploadReceipt: (files: File[]) => {
    const body = new FormData();
    files.forEach((f) => body.append("file", f));
    return api<ReceiptDraft>("/receipts", { method: "POST", body });
  },
  /** replaceTransactionId: CSV statement row of this same payment, removed so it is counted once. */
  confirmReceipt: (id: number, body: PurchaseInput, replaceTransactionId?: number) =>
    api<PurchaseResult>(`/receipts/${id}/confirm${replaceTransactionId ? `?replaceTransactionId=${replaceTransactionId}` : ""}`, {
      method: "POST",
      body: JSON.stringify(body),
    }),

  csvPreview: (file: File) => api<CsvPreview>("/imports/csv/preview", { method: "POST", body: upload(file) }),
  csvNormalize: (rows: string[][], mapping: ColumnMapping) =>
    api<{ rows: NormalizedRow[]; aiCategorized: boolean }>("/imports/csv/normalize", {
      method: "POST",
      body: JSON.stringify({ rows, mapping }),
    }),
  csvConfirm: (rows: ImportRow[]) => api<ImportResult>("/imports/csv/confirm", { method: "POST", body: JSON.stringify({ rows }) }),
};
