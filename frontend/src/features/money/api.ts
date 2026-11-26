import { api } from "@/lib/api";

export type TransactionType = "INCOME" | "EXPENSE";

export type Transaction = {
  id: number;
  type: TransactionType;
  amount: number;
  occurredOn: string;
  categoryCode: string;
  categoryName: string;
  description: string | null;
  source: "MANUAL" | "CSV" | "RECEIPT" | "BILL";
};

export type MonthSummary = { month: string; income: number; expense: number; balance: number; today: string };

export type Bill = {
  id: number;
  name: string;
  amount: number;
  dayOfMonth: number;
  categoryCode: string;
  categoryName: string;
  active: boolean;
  nextDueOn: string;
};

export type BillInput = { name: string; amount: number; dayOfMonth: number; categoryCode: string; active?: boolean };

export type Budget = {
  id: number;
  month: string;
  categoryCode: string;
  categoryName: string;
  limitAmount: number;
  spent: number;
  remaining: number;
};

export const moneyApi = {
  transactions: (month: string) => api<Transaction[]>(`/transactions?month=${month}`),
  summary: (month: string) => api<MonthSummary>(`/transactions/summary?month=${month}`),
  createTransaction: (body: { type: TransactionType; amount: number; occurredOn: string; categoryCode: string; description?: string }) =>
    api<Transaction>("/transactions", { method: "POST", body: JSON.stringify(body) }),
  deleteTransaction: (id: number) => api<void>(`/transactions/${id}`, { method: "DELETE" }),

  bills: () => api<Bill[]>("/recurring-bills"),
  createBill: (body: BillInput) => api<Bill>("/recurring-bills", { method: "POST", body: JSON.stringify(body) }),
  deleteBill: (id: number) => api<void>(`/recurring-bills/${id}`, { method: "DELETE" }),

  budgets: (month: string) => api<Budget[]>(`/budgets?month=${month}`),
  upsertBudget: (body: { month: string; categoryCode: string; limitAmount: number }) =>
    api<Budget[]>("/budgets", { method: "PUT", body: JSON.stringify(body) }),
  deleteBudget: (id: number) => api<void>(`/budgets/${id}`, { method: "DELETE" }),
};
