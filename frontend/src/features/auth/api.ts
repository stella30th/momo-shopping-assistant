import { api } from "@/lib/api";

export type UserInfo = { id: number; email: string; displayName: string; demo: boolean };
export type AuthResponse = { accessToken: string; user: UserInfo };
export type Me = UserInfo & { today: string; simulated: boolean };

export const authApi = {
  login: (email: string, password: string) =>
    api<AuthResponse>("/auth/login", { method: "POST", body: JSON.stringify({ email, password }) }),
  register: (email: string, password: string, displayName: string) =>
    api<AuthResponse>("/auth/register", { method: "POST", body: JSON.stringify({ email, password, displayName }) }),
  demo: () => api<AuthResponse>("/auth/demo", { method: "POST" }),
  me: () => api<Me>("/me"),
};
