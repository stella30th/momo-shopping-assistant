"use client";

import { Bar, CartesianGrid, Cell, ComposedChart, Legend, Line, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { formatMonth, formatVnd, monthOf } from "@/lib/format";
import { savedOf, type PlanMonth } from "./api";

const SERIES = [
  { key: "fixed", label: "Chi cố định", color: "#64748b" },
  { key: "living", label: "Chi sinh hoạt", color: "#94a3b8" },
  { key: "reorder", label: "Chi tái mua", color: "#f59e0b" },
  { key: "buffer", label: "Đệm 5%", color: "#cbd5e1" },
  { key: "saving", label: "Tiết kiệm", color: "#a50064" },
] as const;

const millions = (v: number) => `${Math.round(v / 100_000) / 10}tr`;

/** Stacked monthly bars (spec S5) plus the running total against the goal. Click a month to select it. */
export function PlanChart({
  months,
  goal,
  selected,
  onSelect,
}: {
  months: PlanMonth[];
  goal: number;
  selected?: string | null;
  onSelect?: (month: string) => void;
}) {
  let running = 0;
  const data = months.map((m) => {
    running += savedOf(m);
    return {
      month: m.month,
      label: formatMonth(monthOf(m.month)) + (m.actual != null ? " ✓" : ""),
      fixed: m.fixedFc,
      living: m.livingFc,
      reorder: m.reorderFc,
      buffer: m.buffer,
      saving: savedOf(m),
      cumulative: running,
    };
  });

  return (
    <div className="h-80 w-full">
      <ResponsiveContainer>
        <ComposedChart
          data={data}
          margin={{ top: 8, right: 8, bottom: 0, left: 0 }}
          onClick={(e) => {
            const i = typeof e?.activeTooltipIndex === "number" ? e.activeTooltipIndex : Number(e?.activeTooltipIndex);
            if (onSelect && Number.isInteger(i) && data[i]) onSelect(data[i].month);
          }}
        >
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis dataKey="label" tick={{ fontSize: 12 }} />
          <YAxis tickFormatter={millions} tick={{ fontSize: 12 }} width={44} domain={[0, (max: number) => Math.max(max, goal)]} />
          <Tooltip formatter={(v, name) => [formatVnd(Number(v)), name]} />
          <Legend wrapperStyle={{ fontSize: 12 }} />
          {SERIES.map((s) => (
            <Bar key={s.key} dataKey={s.key} name={s.label} stackId="month" fill={s.color} cursor="pointer" isAnimationActive={false}>
              {s.key === "saving" &&
                data.map((d) => <Cell key={d.month} stroke={d.month === selected ? "#111827" : undefined} strokeWidth={2} />)}
            </Bar>
          ))}
          <Line isAnimationActive={false} dataKey="cumulative" name="Tích lũy" stroke="#0f766e" strokeWidth={2} dot={{ r: 3 }} type="monotone" />
          <ReferenceLine y={goal} stroke="#0f766e" strokeDasharray="6 4" label={{ value: "Mục tiêu", fontSize: 11, position: "insideTopRight" }} />
        </ComposedChart>
      </ResponsiveContainer>
    </div>
  );
}
