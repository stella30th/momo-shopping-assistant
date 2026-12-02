"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import clsx from "clsx";
import { Button } from "@/components/ui";
import { useToast } from "@/components/toast";
import { authApi } from "@/features/auth/api";
import { TimeTravelBar } from "@/features/demo/time-travel-bar";
import { notificationsApi } from "@/features/notifications/api";
import { loginUrl } from "@/lib/auth-redirect";
import { clearToken, getToken } from "@/lib/auth-storage";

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
  const qc = useQueryClient();
  const toast = useToast();

  // Signed-out visitors are sent to the login page (remembering this page) without ever seeing the app:
  // nothing below renders and no API call is made until a token exists.
  const [signedIn, setSignedIn] = useState(false);
  const signedOut = useRef(false); // set by the button below, so the guard does not send a second redirect with ?next=
  useEffect(() => {
    if (signedOut.current) return;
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

  // The token is a JWT kept in the browser (there is no server session), so signing out means forgetting it.
  // Cached data is dropped too, so the next person on this browser never sees the previous account.
  const signOut = () => {
    signedOut.current = true;
    clearToken();
    qc.clear();
    setSignedIn(false);
    router.replace("/login");
    toast("Đã đăng xuất");
  };

  if (!signedIn) return null;

  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <aside className="flex flex-col border-b bg-white md:sticky md:top-0 md:h-screen md:w-60 md:shrink-0 md:border-b-0 md:border-r">
        <div className="px-4 py-4 font-semibold text-brand">Trợ lý tủ đồ</div>
        <nav aria-label="Điều hướng chính" className="flex gap-1 overflow-x-auto px-2 pb-2 md:flex-1 md:flex-col md:overflow-y-auto md:pb-0">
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

        {/* Account block: who is signed in and the way out, pinned to the bottom of the sidebar. */}
        <div className="flex items-center justify-between gap-2 border-t px-4 py-3 md:mt-auto">
          <span className="min-w-0 truncate text-sm text-zinc-600" title={me.data?.displayName}>
            {me.data?.displayName}
          </span>
          <Button variant="secondary" className="shrink-0 px-3 py-1" onClick={signOut}>
            Đăng xuất
          </Button>
        </div>
      </aside>

      <div className="flex-1">
        <header className="border-b bg-white px-4 py-3">
          <TimeTravelBar />
        </header>
        <main className="p-4 md:p-6">{children}</main>
      </div>
    </div>
  );
}
