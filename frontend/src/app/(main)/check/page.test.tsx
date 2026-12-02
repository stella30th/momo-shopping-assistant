import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { Providers } from "@/app/providers";
import type { PurchaseCheck } from "@/features/advisor/api";
import PurchaseCheckPage from "./page";

const { check, savePurchase } = vi.hoisted(() => ({ check: vi.fn(), savePurchase: vi.fn() }));

vi.mock("@/features/auth/use-me", () => ({ useMe: () => ({ data: { today: "2026-12-02" } }) }));
vi.mock("@/features/categories/api", () => ({
  useCategories: () => ({ data: [{ code: "SHOPPING", name: "Mua sắm" }] }),
}));
vi.mock("@/features/advisor/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/advisor/api")>()),
  advisorApi: { check },
}));
vi.mock("@/features/ingestion/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/ingestion/api")>()),
  ingestionApi: { savePurchase },
}));

const RESULT: PurchaseCheck = {
  categoryCode: "SHOPPING",
  categoryName: "Mua sắm",
  advice: "Bạn không nên mua Áo khoác ngay lúc này.",
  aiGenerated: true,
  facts: {
    name: "Áo khoác",
    price: 1_600_000,
    duplicate: { found: false, warn: false, thresholdPercent: 20, productName: null, percentLeft: 0, daysLeft: 0, runoutOn: null },
    budget: { hasBudget: true, warn: true, limit: 1_500_000, spent: 0, spentAfter: 1_600_000, overBy: 100_000 },
    liquidity: { warn: false, balance: 42_640_000, balanceAfter: 41_040_000, billsDue: 3_500_000, windowDays: 7 },
    goal: { hasGoal: true, warn: true, goalName: "Du lịch Nhật", monthPlanned: 3_840_000, slack: 869_334, overflow: 730_666, delayDays: 6 },
    warningCount: 2,
    verdict: "AVOID",
  },
};

async function fillAndCheck(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByPlaceholderText("Kem chống nắng La Roche-Posay"), "Áo khoác");
  await user.type(screen.getByPlaceholderText("450.000"), "1600000");
  await user.click(screen.getByRole("button", { name: "Kiểm tra" }));
  await screen.findByText("Nên để sau");
}

function renderPage() {
  render(
    <Providers>
      <PurchaseCheckPage />
    </Providers>,
  );
}

describe("Kiểm tra trước khi mua", () => {
  beforeEach(() => {
    check.mockReset().mockResolvedValue(RESULT);
    savePurchase.mockReset().mockResolvedValue({ totalAmount: 1_600_000, transactionCount: 1, lines: [] });
  });

  it("keeps the check button disabled until name and price are filled", async () => {
    renderPage();
    const button = screen.getByRole("button", { name: "Kiểm tra" }) as HTMLButtonElement;
    expect(button.disabled).toBe(true);
    await userEvent.setup().type(screen.getByPlaceholderText("Kem chống nắng La Roche-Posay"), "Áo khoác");
    expect(button.disabled).toBe(true);
  });

  it("sends the typed name and price and shows verdict, the four checks and the advice", async () => {
    const user = userEvent.setup();
    renderPage();
    await fillAndCheck(user);

    expect(check).toHaveBeenCalledWith({ name: "Áo khoác", price: 1_600_000, categoryCode: undefined });
    expect(screen.getByText("Bạn không nên mua Áo khoác ngay lúc này.")).toBeTruthy();
    for (const title of ["Trùng đồ", "Ngân sách danh mục", "Tác động mục tiêu"]) {
      expect(screen.getByText(title)).toBeTruthy();
    }
    expect(screen.getByText(/Khoản sắp trả/)).toBeTruthy();
    expect(screen.getByText(/trễ khoảng 6 ngày/)).toBeTruthy();
    expect(screen.getByText(/do AI viết/)).toBeTruthy();
  });

  it("submits with Enter", async () => {
    const user = userEvent.setup();
    renderPage();
    await user.type(screen.getByPlaceholderText("450.000"), "1600000");
    await user.type(screen.getByPlaceholderText("Kem chống nắng La Roche-Posay"), "Áo khoác{Enter}");
    await screen.findByText("Nên để sau");
    expect(check).toHaveBeenCalledTimes(1);
  });

  it("buys exactly what was checked and confirms with a toast", async () => {
    const user = userEvent.setup();
    renderPage();
    await fillAndCheck(user);

    await user.click(screen.getByRole("button", { name: "Vẫn mua" }));

    await waitFor(() => expect(savePurchase).toHaveBeenCalledTimes(1));
    expect(savePurchase.mock.calls[0][0]).toEqual({
      purchasedOn: "2026-12-02",
      items: [{ name: "Áo khoác", categoryCode: "SHOPPING", quantity: 1, unitPrice: 1_600_000 }],
    });
    // toast + the inline confirmation
    await waitFor(() => expect(screen.getAllByText(/Đã ghi giao dịch/).length).toBe(2));
  });

  it("blocks buying after the fields were edited, until the check is run again", async () => {
    const user = userEvent.setup();
    renderPage();
    await fillAndCheck(user);

    await user.clear(screen.getByPlaceholderText("450.000"));
    await user.type(screen.getByPlaceholderText("450.000"), "100000");

    expect(screen.getByText(/Bạn đã sửa thông tin sau lần kiểm tra/)).toBeTruthy();
    expect((screen.getByRole("button", { name: "Vẫn mua" }) as HTMLButtonElement).disabled).toBe(true);
    expect(screen.getByRole("button", { name: "Kiểm tra lại" })).toBeTruthy();
    expect(savePurchase).not.toHaveBeenCalled();
  });

  it("“Để sau” clears the form and the result without saving anything", async () => {
    const user = userEvent.setup();
    renderPage();
    await fillAndCheck(user);

    await user.click(screen.getByRole("button", { name: "Để sau" }));

    expect(screen.queryByText("Nên để sau")).toBeNull();
    expect((screen.getByPlaceholderText("Kem chống nắng La Roche-Posay") as HTMLInputElement).value).toBe("");
    expect(savePurchase).not.toHaveBeenCalled();
  });
});
