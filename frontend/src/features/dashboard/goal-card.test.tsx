import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { GoalCard } from "./goal-card";
import type { DashboardGoal } from "./api";

const baseGoal: DashboardGoal = {
  id: 1,
  name: "Quỹ dự phòng & chuyến đi Nhật Bản",
  targetAmount: 30_000_000,
  savedSoFar: 0,
  currentMonth: "2026-12-01",
  monthPlanned: 5_430_000,
  lastMonth: null,
  version: 1,
  feasible: true,
};

describe("GoalCard", () => {
  it("shows surplus from previous month when plan just started", () => {
    render(
      <GoalCard
        goal={{
          ...baseGoal,
          lastMonth: { month: "2026-11-01", saved: 5_770_000, planned: null, inPlan: false },
        }}
      />,
    );
    expect(screen.getByText("Kế hoạch v1")).toBeTruthy();
    expect(screen.getByText(/Phần dư\/tích lũy tháng 11\/2026/)).toBeTruthy();
    expect(screen.getByText(/5\.770\.000/)).toBeTruthy();
    expect(screen.getByText(/Kế hoạch tháng 12\/2026/)).toBeTruthy();
  });

  it("shows closed plan month progress with shortfall badge when last month missed target", () => {
    render(
      <GoalCard
        goal={{
          ...baseGoal,
          savedSoFar: 5_000_000,
          currentMonth: "2027-01-01",
          monthPlanned: 5_960_000,
          version: 3,
          feasible: false,
          lastMonth: { month: "2026-12-01", saved: 5_000_000, planned: 5_430_000, inPlan: true },
        }}
      />,
    );
    expect(screen.getByText("Kế hoạch v3")).toBeTruthy();
    expect(screen.getByText("Tháng 12/2026")).toBeTruthy();
    expect(screen.getByText(/Thiếu 430\.000/)).toBeTruthy();
    expect(screen.getByText(/Kế hoạch tháng 01\/2027/)).toBeTruthy();
    expect(screen.getByText("Kế hoạch kỳ này đang thiếu so với mục tiêu.")).toBeTruthy();
  });

  it("shows closed plan month progress with met badge when last month reached target", () => {
    render(
      <GoalCard
        goal={{
          ...baseGoal,
          savedSoFar: 5_500_000,
          currentMonth: "2027-01-01",
          monthPlanned: 5_960_000,
          version: 2,
          lastMonth: { month: "2026-12-01", saved: 5_500_000, planned: 5_430_000, inPlan: true },
        }}
      />,
    );
    expect(screen.getByText("Tháng 12/2026")).toBeTruthy();
    expect(screen.getByText("Đạt kế hoạch")).toBeTruthy();
  });

  it("shows fallback copy when there is no previous month data", () => {
    render(<GoalCard goal={baseGoal} />);
    expect(screen.getByText(/Chưa có dữ liệu tháng trước/)).toBeTruthy();
  });
});
