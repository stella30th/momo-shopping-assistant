"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Loading, SkeletonCard, SkeletonStats } from "@/components/skeleton";
import { Badge, Card, ErrorText } from "@/components/ui";
import { dashboardApi, relativeDays, type Dashboard } from "@/features/dashboard/api";
import { GoalCard } from "@/features/dashboard/goal-card";
import { TYPE_LABEL } from "@/features/notifications/api";
import { formatDate, formatVnd } from "@/lib/format";

export default function DashboardPage() {
  const q = useQuery({ queryKey: ["dashboard"], queryFn: dashboardApi.get });
  if (q.error) return <ErrorText error={q.error} />;
  if (!q.data) return <DashboardSkeleton />;
  return <DashboardView d={q.data} />;
}

/** Same layout as the loaded page, so nothing jumps when the data arrives. */
function DashboardSkeleton() {
  return (
    <Loading>
      <div className="space-y-4">
        <h1 className="text-2xl font-semibold">Tổng quan</h1>
        <SkeletonStats />
        <SkeletonCard lines={3} />
        <div className="grid gap-4 lg:grid-cols-2">
          <SkeletonCard lines={3} />
          <SkeletonCard lines={3} />
        </div>
        <SkeletonCard lines={3} />
      </div>
    </Loading>
  );
}

function DashboardView({ d }: { d: Dashboard }) {
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">Tổng quan</h1>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <Stat label="Số dư" value={formatVnd(d.balance)} />
        <Stat label="Thu tháng này" value={formatVnd(d.income)} className="text-emerald-600" />
        <Stat label="Chi tháng này" value={formatVnd(d.expense)} />
      </div>

      <GoalCard goal={d.goal} />

      <div className="grid gap-4 lg:grid-cols-2">
        <Card className="space-y-2">
          <SectionTitle title="Sắp hết / sắp hết hạn" hint="trong 7 ngày" href="/inventory" />
          {d.itemsSoon.length === 0 ? (
            <Empty>Không có món nào sắp hết.</Empty>
          ) : (
            <ul className="divide-y divide-zinc-100 text-sm">
              {d.itemsSoon.map((i) => (
                <li key={`${i.itemId}-${i.kind}`} className="flex items-center justify-between gap-2 py-2">
                  <Link href={`/inventory/${i.productId}`} className="min-w-0 break-words hover:underline">
                    {i.name}
                  </Link>
                  <span className="flex shrink-0 items-center gap-2">
                    <Badge color={i.daysLeft < 0 ? "red" : "amber"}>{i.kind === "RUNOUT" ? "Sắp hết" : "Hết hạn"}</Badge>
                    <span className="whitespace-nowrap text-right text-xs text-zinc-500">{relativeDays(i.daysLeft)}</span>
                  </span>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card className="space-y-2">
          <SectionTitle title="Khoản sắp phải trả" hint="trong 7 ngày" href="/money" />
          {d.billsDue.length === 0 ? (
            <Empty>Không có khoản cố định nào đến hạn.</Empty>
          ) : (
            <ul className="divide-y divide-zinc-100 text-sm">
              {d.billsDue.map((b) => (
                <li key={b.id} className="flex items-center justify-between gap-2 py-2">
                  <span className="min-w-0 break-words">{b.name}</span>
                  <span className="flex shrink-0 items-center gap-2">
                    <span className="font-medium">{formatVnd(b.amount)}</span>
                    <span className="text-right text-xs text-zinc-500">
                      {formatDate(b.dueOn)} · {relativeDays(b.daysLeft)}
                    </span>
                  </span>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>

      <Card className="space-y-2">
        <SectionTitle title="Thông báo mới nhất" hint={d.unreadCount > 0 ? `${d.unreadCount} chưa đọc` : undefined} href="/notifications" />
        {d.notifications.length === 0 ? (
          <Empty>Chưa có thông báo.</Empty>
        ) : (
          <ul className="divide-y divide-zinc-100 text-sm">
            {d.notifications.map((n) => (
              <li key={n.id} className="space-y-0.5 py-2">
                <div className="flex flex-wrap items-center gap-2">
                  <Badge color={TYPE_LABEL[n.type].color}>{TYPE_LABEL[n.type].label}</Badge>
                  <span className={n.read ? "text-zinc-600" : "font-medium"}>{n.title}</span>
                  <span className="text-xs text-zinc-400">{formatDate(n.notifyOn)}</span>
                </div>
                {n.body && <p className="text-xs text-zinc-500">{n.body}</p>}
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Link href="/check" className="block rounded-2xl border border-brand/30 bg-brand/5 p-4 text-sm hover:bg-brand/10">
        <span className="font-medium text-brand">Sắp mua gì đó?</span> Kiểm tra trùng đồ, ngân sách và tác động tới mục tiêu trước khi chi →
      </Link>
    </div>
  );
}

function Stat({ label, value, className }: { label: string; value: string; className?: string }) {
  return (
    <Card>
      <p className="text-xs text-zinc-500">{label}</p>
      <p className={`mt-1 text-xl font-semibold ${className ?? ""}`}>{value}</p>
    </Card>
  );
}

function SectionTitle({ title, hint, href }: { title: string; hint?: string; href: string }) {
  return (
    <div className="flex items-baseline justify-between gap-2">
      <h2 className="font-semibold">
        {title} {hint && <span className="text-xs font-normal text-zinc-500">· {hint}</span>}
      </h2>
      <Link href={href} className="inline-block py-2 text-xs text-brand underline">
        Xem tất cả
      </Link>
    </div>
  );
}

function Empty({ children }: { children: React.ReactNode }) {
  return <p className="py-2 text-sm text-zinc-500">{children}</p>;
}
