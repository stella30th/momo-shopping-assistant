"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import clsx from "clsx";
import { authApi } from "@/features/auth/api";
import { TimeTravelBar } from "@/features/demo/time-travel-bar";
import { notificationsApi } from "@/features/notifications/api";
import { loginUrl } from "@/lib/auth-redirect";
import { getToken } from "@/lib/auth-storage";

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

  // Signed-out visitors are sent to the login page (remembering this page) without ever seeing the app:
  // nothing below renders and no API call is made until a token exists.
  const [signedIn, setSignedIn] = useState(false);
  useEffect(() => {
    if (getToken()) setSignedIn(true);
    else router.replace(loginUrl(pathname));
  }, [router, pathname]);

  const me = useQuery({ queryKey: ["me"], queryFn: authApi.me, enabled: signedIn });
  const unread = useQuery({
    queryKey: ["notifications", "unread-count"],
    queryFn: notificationsApi.unreadCount,
    refetchInterval: 60_000,
    enabled: signedIn,
  });

  if (!signedIn) return null;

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
              {item.href === "/notifications" && !!unread.data?.count && (
                <span className="ml-2 rounded-full bg-red-500 px-1.5 py-0.5 text-xs font-medium text-white">
                  {unread.data.count}
                </span>
              )}
            </Link>
          ))}
        </nav>
      </aside>

      <div className="flex-1">
        <header className="flex flex-wrap items-center justify-between gap-2 border-b bg-white px-4 py-3">
          <span className="text-sm text-zinc-600">{me.data?.displayName}</span>
          <TimeTravelBar />
        </header>
        <main className="p-4 md:p-6">{children}</main>
      </div>
    </div>
  );
}
