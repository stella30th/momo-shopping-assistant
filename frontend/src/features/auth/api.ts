import { api } from "@/lib/api";

export type UserInfo = { id: number; email: string; displayName: string; demo: boolean };
export type AuthResponse = { accessToken: string; user: UserInfo };
export type Me = UserInfo & { openingBalance: number; today: string; simulated: boolean };

export const authApi = {
  login: (email: string, password: string) =>
    api<AuthResponse>("/auth/login", { method: "POST", body: JSON.stringify({ email, password }) }),
  register: (email: string, password: string, displayName: string) =>
    api<AuthResponse>("/auth/register", { method: "POST", body: JSON.stringify({ email, password, displayName }) }),
  demo: () => api<AuthResponse>("/auth/demo", { method: "POST" }),
  me: () => api<Me>("/me"),
  /** Sets the balance the user already had before their first recorded transaction (whole VND). */
  setOpeningBalance: (openingBalance: number) =>
    api<Me>("/me", { method: "PATCH", body: JSON.stringify({ openingBalance }) }),
};
