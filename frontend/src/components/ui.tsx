"use client";

import clsx from "clsx";
import { forwardRef, useState } from "react";

export function Card({ className, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return <div className={clsx("rounded-2xl border border-zinc-200 bg-white p-4", className)} {...props} />;
}

type ButtonProps = React.ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "secondary" | "ghost" | "danger" };

export function Button({ variant = "primary", className, ...props }: ButtonProps) {
  return (
    <button
      className={clsx(
        "inline-flex items-center justify-center rounded-lg px-3 py-2 text-sm font-medium transition disabled:opacity-50",
        variant === "primary" && "bg-brand text-white hover:opacity-90",
        variant === "secondary" && "border border-zinc-300 bg-white hover:bg-zinc-50",
        variant === "ghost" && "text-zinc-600 hover:bg-zinc-100",
        variant === "danger" && "text-red-600 hover:bg-red-50",
        className,
      )}
      {...props}
    />
  );
}

export const Input = forwardRef<HTMLInputElement, React.InputHTMLAttributes<HTMLInputElement>>(function Input(
  { className, ...props },
  ref,
) {
  return (
    <input
      ref={ref}
      className={clsx("w-full rounded-lg border border-zinc-300 bg-white px-3 py-2 text-sm outline-none focus:border-brand", className)}
      {...props}
    />
  );
});

/** Password box with an eye button to show or hide what was typed. Hidden again whenever the page is reloaded. */
export const PasswordInput = forwardRef<HTMLInputElement, Omit<React.InputHTMLAttributes<HTMLInputElement>, "type">>(
  function PasswordInput({ className, ...props }, ref) {
    const [visible, setVisible] = useState(false);
    return (
      <div className="relative">
        <Input ref={ref} type={visible ? "text" : "password"} className={clsx("pr-10", className)} {...props} />
        <button
          type="button"
          aria-label={visible ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
          aria-pressed={visible}
          onClick={() => setVisible((v) => !v)}
          className="absolute inset-y-0 right-0 flex w-10 items-center justify-center rounded-r-lg text-zinc-500 hover:text-zinc-800"
        >
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            {visible ? (
              <>
                <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" />
                <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" />
                <path d="M14.12 14.12a3 3 0 1 1-4.24-4.24" />
                <path d="M1 1l22 22" />
              </>
            ) : (
              <>
                <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                <circle cx="12" cy="12" r="3" />
              </>
            )}
          </svg>
        </button>
      </div>
    );
  },
);

export function Select({ className, ...props }: React.SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <select
      className={clsx("w-full rounded-lg border border-zinc-300 bg-white px-3 py-2 text-sm outline-none focus:border-brand", className)}
      {...props}
    />
  );
}

export function Field({ label, children, className }: { label: string; children: React.ReactNode; className?: string }) {
  return (
    <label className={clsx("block text-sm", className)}>
      <span className="mb-1 block text-zinc-600">{label}</span>
      {children}
    </label>
  );
}

/** Same cap as the backend (Vnd.MAX_AMOUNT): 10 tỷ đ. */
export const MAX_AMOUNT = 10_000_000_000;

/** Integer VND input shown with thousands separators; never exceeds MAX_AMOUNT. */
export function MoneyInput({
  value,
  onChange,
  ...props
}: { value: number; onChange: (v: number) => void } & Omit<React.InputHTMLAttributes<HTMLInputElement>, "value" | "onChange">) {
  return (
    <Input
      inputMode="numeric"
      value={value ? value.toLocaleString("vi-VN") : ""}
      onChange={(e) => {
        // Cap digits before Number() so huge pastes never lose precision.
        const digits = e.target.value.replace(/\D/g, "").slice(0, 11);
        onChange(Math.min(Number(digits) || 0, MAX_AMOUNT));
      }}
      {...props}
    />
  );
}

/**
 * Like MoneyInput, but 0 is a real value and an empty box is null. For prices that can be free
 * (buy-one-get-one: the gift line is printed at 0đ), where "not filled in yet" must differ from "0".
 */
export function OptionalMoneyInput({
  value,
  onChange,
  ...props
}: { value: number | null; onChange: (v: number | null) => void } & Omit<React.InputHTMLAttributes<HTMLInputElement>, "value" | "onChange">) {
  return (
    <Input
      inputMode="numeric"
      value={value === null ? "" : value.toLocaleString("vi-VN")}
      onChange={(e) => {
        const digits = e.target.value.replace(/\D/g, "").slice(0, 11);
        onChange(digits === "" ? null : Math.min(Number(digits), MAX_AMOUNT));
      }}
      {...props}
    />
  );
}

const BADGE = {
  gray: "bg-zinc-100 text-zinc-700",
  red: "bg-red-100 text-red-700",
  amber: "bg-amber-100 text-amber-800",
  green: "bg-emerald-100 text-emerald-700",
  brand: "bg-brand/10 text-brand",
} as const;

export function Badge({ color = "gray", children }: { color?: keyof typeof BADGE; children: React.ReactNode }) {
  return <span className={clsx("inline-block rounded-full px-2 py-0.5 text-xs font-medium", BADGE[color])}>{children}</span>;
}

export function Tabs<T extends string>({
  tabs,
  value,
  onChange,
}: {
  tabs: { value: T; label: string }[];
  value: T;
  onChange: (v: T) => void;
}) {
  return (
    <div className="flex gap-1 overflow-x-auto rounded-xl bg-zinc-100 p-1">
      {tabs.map((t) => (
        <button
          key={t.value}
          onClick={() => onChange(t.value)}
          className={clsx(
            "whitespace-nowrap rounded-lg px-3 py-1.5 text-sm",
            value === t.value ? "bg-white font-medium shadow-sm" : "text-zinc-600",
          )}
        >
          {t.label}
        </button>
      ))}
    </div>
  );
}

export function ErrorText({ error }: { error: unknown }) {
  if (!error) return null;
  // Validation errors carry per-field messages ({ "items[0].unitPrice": "Số tiền phải lớn hơn 0" }).
  const details = (error as { details?: unknown }).details;
  const fieldMessages =
    details && typeof details === "object" ? [...new Set(Object.values(details as Record<string, string>))] : [];
  return (
    <div className="text-sm text-red-600">
      <p>{error instanceof Error ? error.message : "Đã có lỗi xảy ra"}</p>
      {fieldMessages.length > 0 && (
        <ul className="list-disc pl-5">
          {fieldMessages.map((m) => (
            <li key={m}>{m}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
