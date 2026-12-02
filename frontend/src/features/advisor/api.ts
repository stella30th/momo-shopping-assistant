import { api } from "@/lib/api";

export type Verdict = "OK" | "CAUTION" | "AVOID";

export type PurchaseFacts = {
  name: string;
  price: number;
  duplicate: {
    found: boolean;
    warn: boolean;
    thresholdPercent: number;
    productName: string | null;
    percentLeft: number;
    daysLeft: number;
    runoutOn: string | null;
  };
  budget: { hasBudget: boolean; warn: boolean; limit: number; spent: number; spentAfter: number; overBy: number };
  liquidity: { warn: boolean; balance: number; balanceAfter: number; billsDue: number; windowDays: number };
  goal: {
    hasGoal: boolean;
    warn: boolean;
    goalName: string | null;
    monthPlanned: number;
    slack: number;
    overflow: number;
    delayDays: number | null;
  };
  warningCount: number;
  verdict: Verdict;
};

export type PurchaseCheck = {
  categoryCode: string;
  categoryName: string;
  facts: PurchaseFacts;
  advice: string;
  aiGenerated: boolean;
};

export type CutSuggestion = {
  kind: "CATEGORY_CUT" | "STRETCH_CYCLE";
  refId: number | null;
  label: string;
  elasticity: "ESSENTIAL" | "FLEXIBLE" | "DISCRETIONARY";
  current: number;
  monthlySave: number;
  periodSave: number;
  percent: number;
  message: string;
};

export type CutSuggestions = {
  goalName: string;
  monthsLeft: number;
  totalPeriodSave: number;
  items: CutSuggestion[];
  summary: string;
  aiGenerated: boolean;
};

export const advisorApi = {
  check: (body: { name: string; price: number; categoryCode?: string }) =>
    api<PurchaseCheck>("/purchase-check", { method: "POST", body: JSON.stringify(body) }),
  /** AI wording for a month of the current plan (month = yyyy-MM); text is null when the AI is unavailable. */
  explainMonth: (goalId: number, month: string) =>
    api<{ text: string | null }>(`/savings-goals/${goalId}/months/${month}/explanation`),
  cutSuggestions: (goalId: number) => api<CutSuggestions>(`/savings-goals/${goalId}/cut-suggestions`),
};

export const VERDICT_TEXT: Record<Verdict, { label: string; color: "green" | "amber" | "red" }> = {
  OK: { label: "Có thể mua", color: "green" },
  CAUTION: { label: "Cân nhắc", color: "amber" },
  AVOID: { label: "Nên để sau", color: "red" },
};
