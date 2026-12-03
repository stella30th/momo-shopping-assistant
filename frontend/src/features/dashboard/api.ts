import { api } from "@/lib/api";
import type { AppNotification } from "@/features/notifications/api";

export type DashboardLastMonth = {
  month: string;
  saved: number;
  planned: number | null;
  inPlan: boolean;
};

export type DashboardGoal = {
  id: number;
  name: string;
  targetAmount: number;
  savedSoFar: number;
  currentMonth: string;
  monthPlanned: number;
  lastMonth: DashboardLastMonth | null;
  version: number;
  feasible: boolean;
};

export type SoonItem = {
  itemId: number;
  productId: number;
  name: string;
  kind: "RUNOUT" | "EXPIRY";
  on: string;
  daysLeft: number;
};

export type DueBill = { id: number; name: string; amount: number; dueOn: string; daysLeft: number };

export type Dashboard = {
  balance: number;
  income: number;
  expense: number;
  goal: DashboardGoal | null;
  itemsSoon: SoonItem[];
  billsDue: DueBill[];
  notifications: AppNotification[];
  unreadCount: number;
};

export const dashboardApi = {
  get: () => api<Dashboard>("/dashboard"),
};

/** "hôm nay", "ngày mai", "còn 3 ngày", "quá 2 ngày". */
export const relativeDays = (d: number) =>
  d === 0 ? "hôm nay" : d === 1 ? "ngày mai" : d > 0 ? `còn ${d} ngày` : `quá ${-d} ngày`;
