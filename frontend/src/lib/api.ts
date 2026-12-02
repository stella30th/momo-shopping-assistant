import { loginUrl } from "./auth-redirect";
import { getToken, clearToken } from "./auth-storage";

export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  constructor(
    public status: number,
    public code: string | undefined,
    message: string,
    public details?: unknown,
  ) {
    super(message);
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set("ngrok-skip-browser-warning", "true");
  const token = getToken();
  // Never send a token to login/register: an expired or stale one makes Spring reject the request with 401.
  if (token && !path.startsWith("/auth/")) headers.set("Authorization", `Bearer ${token}`);
  if (init.body && !(init.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const res = await fetch(`${API_URL}/api${path}`, { ...init, headers });

  // Sign out only if this request carried the current token: a stale request finishing after a new login must not clear it.
  if (res.status === 401 && token && getToken() === token && !path.startsWith("/auth/")) {
    clearToken();
    if (typeof window !== "undefined" && !window.location.pathname.startsWith("/login")) {
      window.location.href = loginUrl(window.location.pathname);
    }
  }
  if (!res.ok) {
    const problem = await res.json().catch(() => ({}));
    throw new ApiError(res.status, problem.code, problem.detail ?? res.statusText, problem.errors);
  }
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}