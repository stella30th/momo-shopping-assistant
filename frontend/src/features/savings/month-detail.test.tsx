import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { Providers } from "@/app/providers";
import type { PlanMonth } from "./api";
import { MonthDetail } from "./month-detail";

const { explainMonth } = vi.hoisted(() => ({ explainMonth: vi.fn() }));

vi.mock("@/features/advisor/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/advisor/api")>()),
  advisorApi: { explainMonth },
}));

function month(over: Partial<PlanMonth> = {}): PlanMonth {
  return {
    month: "2027-02-01",
    incomeFc: 15_000_000,
    fixedFc: 4_650_000,
    livingFc: 2_600_000,
    reorderFc: 4_245_000,
    buffer: 750_000,
    capacity: 2_755_000,
    planned: 2_500_000,
    actual: null,
    previousPlanned: null,
    reorderItems: [{ productId: 1, name: "Nước hoa Chanel", on: "2027-02-11", price: 2_400_000 }],
    ...over,
  };
}

const light = month({ month: "2027-01-01", reorderFc: 815_000, planned: 5_960_000, capacity: 6_185_000, reorderItems: [] });
const normal = month({ month: "2027-03-01", reorderFc: 1_265_000, planned: 5_480_000, capacity: 5_735_000, reorderItems: [] });
const all = [month(), light, normal];

function renderDetail(props: { current: boolean; month?: PlanMonth }) {
  render(
    <Providers>
      <MonthDetail month={props.month ?? month()} all={all} goalId={7} current={props.current} />
    </Providers>,
  );
}

describe("MonthDetail explanation", () => {
  beforeEach(() => explainMonth.mockReset());

  it("shows the AI wording, labelled, once it arrives", async () => {
    explainMonth.mockResolvedValue({ text: "Tháng 2 nhiều đồ phải mua lại nên để dành ít hơn." });
    renderDetail({ current: true });
    await screen.findByText("Tháng 2 nhiều đồ phải mua lại nên để dành ít hơn.");
    expect(screen.getByText(/do AI viết/)).toBeTruthy();
    expect(explainMonth).toHaveBeenCalledWith(7, "2027-02");
  });

  it("keeps the built-in sentence when the AI has nothing to say", async () => {
    explainMonth.mockResolvedValue({ text: null });
    renderDetail({ current: true });
    await screen.findByText(/cùng đến kỳ mua lại \(khoảng 4\.245\.000/);
    expect(screen.queryByText(/do AI viết/)).toBeNull();
  });

  it("does not ask the AI about an old plan version or a closed month", () => {
    renderDetail({ current: false });
    renderDetail({ current: true, month: month({ actual: 2_400_000 }) });
    expect(explainMonth).not.toHaveBeenCalled();
  });
});
