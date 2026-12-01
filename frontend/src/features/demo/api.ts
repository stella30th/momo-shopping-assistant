import { api } from "@/lib/api";

export type TimeTravelResult = { today: string; simulated: boolean; newNotifications: number };

export const demoApi = {
  timeTravel: (days: number) =>
    api<TimeTravelResult>("/demo/time-travel", { method: "POST", body: JSON.stringify({ days }) }),
  resetTime: () => api<TimeTravelResult>("/demo/time-travel/reset", { method: "POST" }),
};
