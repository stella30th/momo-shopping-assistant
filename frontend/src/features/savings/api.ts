import { api } from "@/lib/api";

export type ReorderItem = { productId: number; name: string; on: string; price: number };

export type PlanMonth = {
  month: string; // yyyy-MM-01
  incomeFc: number;
  fixedFc: number;
  livingFc: number;
  reorderFc: number;
  buffer: number;
  capacity: number;
  planned: number;
  actual: number | null;
  previousPlanned: number | null;
  reorderItems: ReorderItem[];
};

export type PlanReason = "INITIAL" | "MONTH_CLOSED" | "OVERSPEND" | "MANUAL";

export type PlanVersion = { version: number; reason: PlanReason; note: string | null; createdAt: string };

export type SavingsGoal = {
  id: number | null;
  name: string;
  targetAmount: number;
  startMonth: string;
  months: number;
  status: "ACTIVE" | "DONE" | "CANCELLED";
  currentVersion: number;
};

export type SavingsPlan = {
  goal: SavingsGoal;
  version: number;
  versions: PlanVersion[];
  months: PlanMonth[];
  plannedTotal: number;
  savedSoFar: number;
  feasible: boolean;
  shortfall: number;
  minMonths: number | null;
};

export type GoalInput = { name: string; targetAmount: number; months: number; startMonth?: string };

export const savingsApi = {
  list: () => api<SavingsGoal[]>("/savings-goals"),
  preview: (body: GoalInput) => api<SavingsPlan>("/savings-goals/preview", { method: "POST", body: JSON.stringify(body) }),
  create: (body: GoalInput) => api<SavingsPlan>("/savings-goals", { method: "POST", body: JSON.stringify(body) }),
  plan: (id: number, version?: number) =>
    api<SavingsPlan>(`/savings-goals/${id}/plan${version ? `?version=${version}` : ""}`),
  rebalance: (id: number) => api<SavingsPlan>(`/savings-goals/${id}/rebalance`, { method: "POST" }),
};

export const REASON_LABEL: Record<PlanReason, string> = {
  INITIAL: "Kế hoạch ban đầu",
  MONTH_CLOSED: "Chốt tháng",
  OVERSPEND: "Chi vượt dự kiến",
  MANUAL: "Cập nhật thủ công",
};

/** What the month saves: the real result once closed, the plan otherwise. */
export const savedOf = (m: PlanMonth) => m.actual ?? m.planned;
