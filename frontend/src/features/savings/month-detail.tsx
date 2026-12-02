"use client";

import { Card } from "@/components/ui";
import { formatDate, formatMonth, formatVnd, monthOf } from "@/lib/format";
import { savedOf, type PlanMonth } from "./api";

/**
 * Why this month saves more or less (spec S5). Built from the plan numbers: the algorithm decides the money,
 * this only puts it into words.
 */
export function explainMonth(m: PlanMonth, all: PlanMonth[]) {
  const label = `Tháng ${formatMonth(monthOf(m.month))}`;
  if (m.actual != null) {
    const diff = m.actual - m.planned;
    return `${label} đã chốt: để dành được ${formatVnd(m.actual)} (kế hoạch ${formatVnd(m.planned)}, ${
      diff >= 0 ? "hơn " : "thiếu "
    }${formatVnd(Math.abs(diff))}).`;
  }
  const open = all.filter((x) => x.actual == null);
  const avgReorder = open.reduce((s, x) => s + x.reorderFc, 0) / Math.max(1, open.length);
  const top = [...m.reorderItems].sort((a, b) => b.price - a.price).slice(0, 3).map((i) => i.name);
  const slack = Math.max(0, m.capacity - m.planned);
  const slackText = slack > 0 ? ` Sau khi để dành vẫn còn khoảng ${formatVnd(slack)} để xoay xở, như các tháng khác.` : "";

  if (m.reorderFc > avgReorder * 1.3 && top.length > 0) {
    return `${label} có ${top.join(", ")} cùng đến kỳ mua lại (khoảng ${formatVnd(m.reorderFc)}), nên kế hoạch chỉ giữ ${formatVnd(
      m.planned,
    )}.${slackText}`;
  }
  if (m.reorderFc < avgReorder * 0.7) {
    return `${label} ít đồ cần mua lại (${formatVnd(m.reorderFc)}), nên gánh nhiều hơn: để dành ${formatVnd(m.planned)}.${slackText}`;
  }
  return `${label} chi tái mua ở mức bình thường (${formatVnd(m.reorderFc)}), để dành ${formatVnd(m.planned)}.${slackText}`;
}

export function MonthDetail({ month, all }: { month: PlanMonth; all: PlanMonth[] }) {
  const rows: [string, number][] = [
    ["Thu nhập dự kiến", month.incomeFc],
    ["Chi cố định", -month.fixedFc],
    ["Chi sinh hoạt", -month.livingFc],
    ["Chi tái mua", -month.reorderFc],
    ["Đệm 5%", -month.buffer],
  ];
  const change = month.previousPlanned != null && month.actual == null ? month.planned - month.previousPlanned : 0;

  return (
    <Card className="space-y-3">
      <h3 className="font-semibold">Tháng {formatMonth(monthOf(month.month))}</h3>
      <p className="rounded-lg bg-brand/5 px-3 py-2 text-sm text-zinc-800">{explainMonth(month, all)}</p>
      <dl className="grid grid-cols-2 gap-x-4 gap-y-1 text-sm">
        {rows.map(([k, v]) => (
          <div key={k} className="contents">
            <dt className="text-zinc-500">{k}</dt>
            <dd className="text-right tabular-nums">{formatVnd(v)}</dd>
          </div>
        ))}
        <dt className="font-medium">Có thể để dành</dt>
        <dd className="text-right font-medium tabular-nums">{formatVnd(month.capacity)}</dd>
        <dt className="font-medium text-brand">{month.actual != null ? "Đã để dành" : "Kế hoạch để dành"}</dt>
        <dd className="text-right font-medium tabular-nums text-brand">
          {formatVnd(savedOf(month))}
          {change !== 0 && (
            <span className={change > 0 ? "ml-1 text-amber-700" : "ml-1 text-emerald-700"}>
              ({change > 0 ? "+" : "−"}
              {formatVnd(Math.abs(change))} so với bản trước)
            </span>
          )}
        </dd>
      </dl>
      {month.reorderItems.length > 0 && (
        <div className="space-y-1">
          <p className="text-sm font-medium">Dự kiến mua lại trong tháng</p>
          <ul className="divide-y text-sm">
            {month.reorderItems.map((i) => (
              <li key={`${i.productId}-${i.on}`} className="flex justify-between gap-2 py-1">
                <span>
                  {i.name} <span className="text-zinc-500">· {formatDate(i.on)}</span>
                </span>
                <span className="tabular-nums">{formatVnd(i.price)}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </Card>
  );
}
