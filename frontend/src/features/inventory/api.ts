import { api } from "@/lib/api";

export type CycleSource = "DEFAULT" | "LEARNED";
export type ItemFlag = "RUNOUT_SOON" | "RUN_OUT" | "EXPIRY_SOON" | "EXPIRED";

export type InventoryItem = {
  id: number;
  productId: number;
  productName: string;
  categoryCode: string;
  categoryName: string;
  purchasedOn: string;
  quantity: number;
  unitPrice: number;
  expiryDate: string | null;
  predictedRunoutOn: string;
  status: "ACTIVE" | "USED_UP" | "EXPIRED" | "DISCARDED";
  finishedOn: string | null;
  daysLeft: number;
  percentLeft: number;
  cycleDays: number;
  cycleSource: CycleSource;
  flags: ItemFlag[];
};

export type ProductDetail = {
  id: number;
  name: string;
  categoryCode: string;
  categoryName: string;
  sizeValue: number | null;
  sizeUnit: string | null;
  cycleDays: number;
  defaultCycleDays: number;
  cycleSource: CycleSource;
  observationCount: number;
  lastUnitPrice: number | null;
  averageUnitPrice: number;
  nextPurchaseOn: string | null;
  history: InventoryItem[];
};

export const inventoryApi = {
  list: () => api<InventoryItem[]>("/inventory"),
  product: (id: number) => api<ProductDetail>(`/inventory/products/${id}`),
  finish: (itemId: number) => api<InventoryItem>(`/inventory/${itemId}/finish`, { method: "POST" }),
  discard: (itemId: number) => api<InventoryItem>(`/inventory/${itemId}/discard`, { method: "POST" }),
};
