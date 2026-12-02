"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/ui";
import { useMe } from "@/features/auth/use-me";
import { formatDate } from "@/lib/format";
import { demoApi, type TimeTravelResult } from "./api";

const STEPS = [1, 7, 30];

/** Header control for the virtual clock (spec §3): +1 / +7 / +30 days, back to the real date. */
export function TimeTravelBar() {
  const qc = useQueryClient();
  const me = useMe();
  const [message, setMessage] = useState<string | null>(null);

  const onDone = (r: TimeTravelResult) => {
    const parts = [r.newNotifications > 0 ? `${r.newNotifications} thông báo mới` : "Không có thông báo mới"];
    if (r.generatedTransactions > 0) parts.push(`${r.generatedTransactions} giao dịch mẫu`);
    setMessage(parts.join(" · "));
    // Every screen depends on "today": refetch everything.
    qc.invalidateQueries();
  };
  // A trip that fails midway leaves the clock on the last day that was completed: show that date, not the old one.
  const travel = useMutation({ mutationFn: demoApi.timeTravel, onSuccess: onDone, onError: () => qc.invalidateQueries() });
  const reset = useMutation({ mutationFn: demoApi.resetTime, onSuccess: onDone });
  const reload = useMutation({
    mutationFn: demoApi.reloadSampleData,
    meta: { successMessage: "Đã nạp lại dữ liệu mẫu" },
    onSuccess: () => {
      setMessage(null);
      qc.invalidateQueries();
    },
  });
  const busy = travel.isPending || reset.isPending || reload.isPending;
  const demo = me.data?.demo ?? false;

  return (
    <div className="flex flex-wrap items-center gap-2 text-sm">
      <span className={me.data?.simulated ? "rounded bg-amber-100 px-2 py-1 text-amber-800" : "rounded bg-zinc-100 px-2 py-1"}>
        Hôm nay: {me.data ? formatDate(me.data.today) : "…"}
        {me.data?.simulated && " (ảo)"}
      </span>
      {STEPS.map((d) => (
        <Button key={d} variant="secondary" className="px-2 py-1" disabled={busy} onClick={() => travel.mutate(d)}>
          +{d} ngày
        </Button>
      ))}
      {me.data?.simulated && (
        <Button variant="ghost" className="px-2 py-1" disabled={busy} onClick={() => reset.mutate()}>
          {demo ? "Về ngày gốc" : "Về hôm nay"}
        </Button>
      )}
      {demo && (
        <>
          <span className="rounded bg-brand/10 px-2 py-1 text-brand" title="Tài khoản demo dùng dữ liệu mẫu của nhân vật Linh">
            Dữ liệu mẫu
          </span>
          <Button
            variant="ghost"
            className="px-2 py-1"
            disabled={busy}
            onClick={() => {
              if (window.confirm("Xóa mọi thay đổi và nạp lại dữ liệu mẫu ban đầu?")) reload.mutate();
            }}
          >
            Nạp lại dữ liệu mẫu
          </Button>
        </>
      )}
      {busy && <span className="text-zinc-500">{reload.isPending ? "Đang nạp…" : "Đang tua…"}</span>}
      {!busy && message && <span className="text-zinc-500">{message}</span>}
      {(travel.error || reset.error) && <span className="text-red-600">Tua thời gian thất bại</span>}
      {reload.error && <span className="text-red-600">Nạp lại dữ liệu thất bại</span>}
    </div>
  );
}
