"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Input, PasswordInput } from "@/components/ui";
import { authApi, type AuthResponse } from "@/features/auth/api";
import { authPageUrl, safeNext } from "@/lib/auth-redirect";
import { setToken } from "@/lib/auth-storage";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [next, setNext] = useState<string | null>(null);

  useEffect(() => {
    setNext(new URLSearchParams(window.location.search).get("next"));
  }, []);

  async function run(fn: () => Promise<AuthResponse>) {
    setLoading(true);
    setError(null);
    try {
      const res = await fn();
      setToken(res.accessToken);
      // Back to the page the visitor first asked for (set by the guard in AppShell), else the dashboard.
      router.replace(safeNext(new URLSearchParams(window.location.search).get("next")));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Đã có lỗi xảy ra");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm rounded-2xl bg-white p-6 shadow-sm">
        <h1 className="text-xl font-semibold">Đăng nhập</h1>
        <p className="mt-1 text-sm text-zinc-500">Trợ lý chi tiêu & tủ đồ</p>

        <form
          className="mt-6 space-y-3"
          onSubmit={(e) => {
            e.preventDefault();
            run(() => authApi.login(email, password));
          }}
        >
          <Input
            type="email"
            placeholder="Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
          <PasswordInput
            autoComplete="current-password"
            placeholder="Mật khẩu"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
          {error && <p className="text-sm text-red-600">{error}</p>}
          <button disabled={loading} className="w-full rounded-lg bg-zinc-900 py-2 text-white disabled:opacity-50">
            Đăng nhập
          </button>
        </form>

        <button
          disabled={loading}
          onClick={() => run(authApi.demo)}
          className="mt-3 w-full rounded-lg bg-brand py-2 font-medium text-white disabled:opacity-50"
        >
          Vào tài khoản demo
        </button>

        <p className="mt-4 text-center text-sm text-zinc-500">
          Chưa có tài khoản?{" "}
          <Link href={authPageUrl("register", next)} className="font-medium text-brand hover:underline">
            Tạo tài khoản
          </Link>
        </p>
      </div>
    </main>
  );
}
