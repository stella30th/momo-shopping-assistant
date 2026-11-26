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
  transactionId: number;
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

export const ingestionApi = {
  savePurchase: (body: PurchaseInput) => api<PurchaseResult>("/purchases", { method: "POST", body: JSON.stringify(body) }),
};
