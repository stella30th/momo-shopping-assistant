"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect } from "react";
import { useQuery } from "@tanstack/react-query";
import clsx from "clsx";
import { authApi } from "@/features/auth/api";
import { getToken } from "@/lib/auth-storage";
import { formatDate } from "@/lib/format";

const NAV = [
  { href: "/dashboard", label: "Tổng quan" },
  { href: "/add", label: "Thêm giao dịch" },
  { href: "/inventory", label: "Tủ đồ" },
  { href: "/savings", label: "Kế hoạch tiết kiệm" },
  { href: "/check", label: "Kiểm tra trước khi mua" },
  { href: "/money", label: "Thu chi" },
  { href: "/notifications", label: "Thông báo" },
];

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();

  useEffect(() => {
    if (!getToken()) router.replace("/login");
  }, [router]);

  const me = useQuery({ queryKey: ["me"], queryFn: authApi.me });

  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <aside className="border-b bg-white md:w-60 md:border-b-0 md:border-r">
        <div className="px-4 py-4 font-semibold text-brand">Trợ lý tủ đồ</div>
        <nav className="flex gap-1 overflow-x-auto px-2 pb-2 md:flex-col md:pb-0">
          {NAV.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className={clsx(
                "whitespace-nowrap rounded-lg px-3 py-2 text-sm",
                pathname.startsWith(item.href) ? "bg-brand/10 font-medium text-brand" : "text-zinc-600 hover:bg-zinc-100",
              )}
            >
              {item.label}
            </Link>
          ))}
        </nav>
      </aside>

      <div className="flex-1">
        <header className="flex items-center justify-between gap-2 border-b bg-white px-4 py-3">
          <span className="text-sm text-zinc-600">{me.data?.displayName}</span>
          {/* Time-travel bar — wired up in the demo feature (spec §3). */}
          <div className="flex items-center gap-2 text-sm">
            <span className="rounded bg-zinc-100 px-2 py-1">
              Hôm nay: {me.data ? formatDate(me.data.today) : "…"}
              {me.data?.simulated && " (ảo)"}
            </span>
          </div>
        </header>
        <main className="p-4 md:p-6">{children}</main>
      </div>
    </div>
  );
}
