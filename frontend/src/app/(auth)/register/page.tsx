"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { Button, Field, Input, MoneyInput, PasswordInput } from "@/components/ui";
import { useToast } from "@/components/toast";
import { authApi } from "@/features/auth/api";
import { NAME_MAX, PASSWORD_MAX, validateRegister, type RegisterForm } from "@/features/auth/register-validation";
import { ApiError } from "@/lib/api";
import { authPageUrl, safeNext } from "@/lib/auth-redirect";
import { setToken } from "@/lib/auth-storage";

const EMPTY: RegisterForm = { displayName: "", email: "", password: "", confirmPassword: "" };

export default function RegisterPage() {
  const router = useRouter();
  const qc = useQueryClient();
  const toast = useToast();
  const [form, setForm] = useState<RegisterForm>(EMPTY);
  const [balance, setBalance] = useState(0); // optional: what the user already has, saved as the opening balance
  const [submitted, setSubmitted] = useState(false); // field errors only show after the first attempt
  const [emailTaken, setEmailTaken] = useState<string | null>(null); // the address the server refused
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [next, setNext] = useState<string | null>(null);

  useEffect(() => {
    setNext(new URLSearchParams(window.location.search).get("next"));
  }, []);

  const set = (field: keyof RegisterForm) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [field]: e.target.value }));

  const errors = submitted ? validateRegister(form) : {};
  const emailError = errors.email ?? (emailTaken !== null && emailTaken === form.email.trim().toLowerCase()
    ? "Email này đã được đăng ký. Hãy đăng nhập hoặc dùng email khác."
    : undefined);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (loading) return;
    setSubmitted(true);
    setError(null);
    if (Object.keys(validateRegister(form)).length > 0) return;

    setLoading(true);
    try {
      const email = form.email.trim();
      const res = await authApi.register(email, form.password, form.displayName.trim());
      setToken(res.accessToken);
      if (balance > 0) {
        // The account exists already, so a failure here must not trap the user on this page: they can still use the app.
        await authApi.setOpeningBalance(balance).catch(() => toast("Đã tạo tài khoản nhưng chưa lưu được số dư đầu kỳ", "error"));
      }
      qc.clear(); // a new account starts empty: never show cached data from whoever used this browser before
      router.replace(safeNext(new URLSearchParams(window.location.search).get("next")));
    } catch (err) {
      if (err instanceof ApiError && err.code === "EMAIL_TAKEN") setEmailTaken(form.email.trim().toLowerCase());
      else if (err instanceof ApiError) setError(err.message);
      else setError("Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi thử lại.");
      setLoading(false);
    }
  }

  const fieldProps = (field: keyof RegisterForm, message?: string) => ({
    "aria-invalid": message ? true : undefined,
    "aria-describedby": message ? `${field}-error` : undefined,
    disabled: loading,
  });
  const fieldError = (field: keyof RegisterForm, message?: string) =>
    message && (
      <p id={`${field}-error`} role="alert" className="mt-1 text-sm text-red-600">
        {message}
      </p>
    );

  return (
    <main className="flex min-h-screen items-center justify-center px-4 py-8">
      <div className="w-full max-w-sm rounded-2xl bg-white p-6 shadow-sm">
        <h1 className="text-xl font-semibold">Đăng ký</h1>

        <form className="mt-6 space-y-3" noValidate onSubmit={onSubmit}>
          <div>
            <Field label="Họ tên">
              <Input
                autoComplete="name"
                maxLength={NAME_MAX + 50}
                value={form.displayName}
                onChange={set("displayName")}
                {...fieldProps("displayName", errors.displayName)}
              />
            </Field>
            {fieldError("displayName", errors.displayName)}
          </div>
          <div>
            <Field label="Email">
              <Input
                type="email"
                autoComplete="email"
                value={form.email}
                onChange={set("email")}
                {...fieldProps("email", emailError)}
              />
            </Field>
            {fieldError("email", emailError)}
          </div>
          <div>
            <Field label="Mật khẩu">
              <PasswordInput
                autoComplete="new-password"
                maxLength={PASSWORD_MAX + 50}
                value={form.password}
                onChange={set("password")}
                {...fieldProps("password", errors.password)}
              />
            </Field>
            {fieldError("password", errors.password)}
          </div>
          <div>
            <Field label="Xác nhận mật khẩu">
              <PasswordInput
                autoComplete="new-password"
                maxLength={PASSWORD_MAX + 50}
                value={form.confirmPassword}
                onChange={set("confirmPassword")}
                {...fieldProps("confirmPassword", errors.confirmPassword)}
              />
            </Field>
            {fieldError("confirmPassword", errors.confirmPassword)}
          </div>

          <div>
            <Field label="Số dư hiện có (không bắt buộc)">
              <MoneyInput value={balance} onChange={setBalance} placeholder="0" disabled={loading} />
            </Field>
            <p className="mt-1 text-xs text-zinc-500">Số tiền bạn đang có hôm nay, dùng làm số dư đầu kỳ. Bỏ trống nếu bắt đầu từ 0.</p>
          </div>

          {error && (
            <p role="alert" className="text-sm text-red-600">
              {error}
            </p>
          )}
          <Button type="submit" disabled={loading} className="w-full py-2">
            {loading ? "Đang tạo tài khoản..." : "Đăng ký"}
          </Button>
        </form>

        <p className="mt-4 text-center text-sm text-zinc-500">
          Đã có tài khoản?{" "}
          <Link href={authPageUrl("login", next)} className="font-medium text-brand hover:underline">
            Đăng nhập
          </Link>
        </p>
      </div>
    </main>
  );
}
