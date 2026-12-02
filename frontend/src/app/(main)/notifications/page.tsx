"use client";

import { SkeletonList } from "@/components/skeleton";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import clsx from "clsx";
import { Badge, Button, Card, ErrorText } from "@/components/ui";
import { notificationsApi, TYPE_LABEL, type AppNotification } from "@/features/notifications/api";
import { formatDate } from "@/lib/format";

export default function NotificationsPage() {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: ["notifications"], queryFn: () => notificationsApi.list() });
  const refresh = () => qc.invalidateQueries({ queryKey: ["notifications"] });
  const readAll = useMutation({ mutationFn: notificationsApi.readAll, meta: { successMessage: "Đã đánh dấu tất cả là đã đọc" }, onSuccess: refresh });
  const unread = list.data?.filter((n) => !n.read).length ?? 0;

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold">Thông báo</h1>
        <Button variant="secondary" disabled={unread === 0 || readAll.isPending} onClick={() => readAll.mutate()}>
          Đánh dấu tất cả đã đọc
        </Button>
      </div>
      <ErrorText error={list.error} />
      {list.isLoading && <SkeletonList count={4} lines={2} />}
      {list.data?.length === 0 && (
        <Card className="text-sm text-zinc-500">
          Chưa có thông báo. Thử bấm <b>+30 ngày</b> ở thanh trên cùng để xem nhắc hạn.
        </Card>
      )}
      <div className="space-y-2">
        {list.data?.map((n) => (
          <NotificationRow key={n.id} n={n} onChanged={refresh} />
        ))}
      </div>
    </div>
  );
}

function NotificationRow({ n, onChanged }: { n: AppNotification; onChanged: () => void }) {
  const read = useMutation({ mutationFn: () => notificationsApi.read(n.id), onSuccess: onChanged });
  const t = TYPE_LABEL[n.type];
  const link =
    n.refType === "INVENTORY_ITEM"
      ? "/inventory"
      : n.refType === "RECURRING_BILL" || n.refType === "BUDGET"
        ? "/money"
        : n.refType === "SAVINGS_GOAL"
          ? "/savings"
          : null;

  return (
    <Card className={clsx("flex items-start gap-3", !n.read && "border-brand/40 bg-brand/5")}>
      <span className={clsx("mt-1.5 h-2 w-2 shrink-0 rounded-full", n.read ? "bg-transparent" : "bg-brand")} />
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex flex-wrap items-center gap-2">
          <Badge color={t.color}>{t.label}</Badge>
          <span className="text-xs text-zinc-500">{formatDate(n.notifyOn)}</span>
        </div>
        <p className="font-medium">{n.title}</p>
        {n.body && <p className="text-sm text-zinc-600">{n.body}</p>}
        {link && (
          <Link href={link} className="text-sm text-brand underline">
            Xem
          </Link>
        )}
      </div>
      {!n.read && (
        <Button variant="ghost" className="shrink-0 px-2 py-1" disabled={read.isPending} onClick={() => read.mutate()}>
          Đã đọc
        </Button>
      )}
    </Card>
  );
}
