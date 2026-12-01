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
    setMessage(r.newNotifications > 0 ? `${r.newNotifications} thông báo mới` : "Không có thông báo mới");
    // Every screen depends on "today": refetch everything.
    qc.invalidateQueries();
  };
  const travel = useMutation({ mutationFn: demoApi.timeTravel, onSuccess: onDone });
  const reset = useMutation({ mutationFn: demoApi.resetTime, onSuccess: onDone });
  const busy = travel.isPending || reset.isPending;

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
          Về hôm nay
        </Button>
      )}
      {busy && <span className="text-zinc-500">Đang tua…</span>}
      {!busy && message && <span className="text-zinc-500">{message}</span>}
      {(travel.error || reset.error) && <span className="text-red-600">Tua thời gian thất bại</span>}
    </div>
  );
}
