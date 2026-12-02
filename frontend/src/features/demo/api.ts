import { api } from "@/lib/api";

export type TimeTravelResult = {
  today: string;
  simulated: boolean;
  newNotifications: number;
  /** Transactions the demo account was given for the skipped days (0 for other accounts, or when already filled). */
  generatedTransactions: number;
};

export const demoApi = {
  timeTravel: (days: number) =>
    api<TimeTravelResult>("/demo/time-travel", { method: "POST", body: JSON.stringify({ days }) }),
  /** Wipes the demo account and loads the sample persona again (demo account only). */
  reloadSampleData: () => api<TimeTravelResult>("/demo/reset", { method: "POST" }),
  resetTime: () => api<TimeTravelResult>("/demo/time-travel/reset", { method: "POST" }),
};
