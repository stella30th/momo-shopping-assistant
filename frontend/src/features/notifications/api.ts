import { api } from "@/lib/api";

export type NotificationType = "RUNOUT_SOON" | "EXPIRY_SOON" | "EXPIRED" | "BILL_DUE" | "BUDGET_OVER" | "PLAN_REBALANCED";

export type AppNotification = {
  id: number;
  type: NotificationType;
  title: string;
  body: string | null;
  refType: string | null;
  refId: number | null;
  notifyOn: string;
  read: boolean;
};

export const notificationsApi = {
  list: (limit = 100) => api<AppNotification[]>(`/notifications?limit=${limit}`),
  unreadCount: () => api<{ count: number }>("/notifications/unread-count"),
  read: (id: number) => api<AppNotification>(`/notifications/${id}/read`, { method: "POST" }),
  readAll: () => api<{ count: number }>("/notifications/read-all", { method: "POST" }),
};

export const TYPE_LABEL: Record<NotificationType, { label: string; color: "amber" | "red" | "brand" | "gray" | "green" }> = {
  RUNOUT_SOON: { label: "Sắp hết", color: "amber" },
  EXPIRY_SOON: { label: "Sắp hết hạn", color: "amber" },
  EXPIRED: { label: "Hết hạn", color: "red" },
  BILL_DUE: { label: "Khoản sắp trả", color: "brand" },
  BUDGET_OVER: { label: "Vượt ngân sách", color: "red" },
  PLAN_REBALANCED: { label: "Kế hoạch", color: "green" },
};
