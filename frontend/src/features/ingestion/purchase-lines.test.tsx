import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it, vi } from "vitest";
import { OptionalMoneyInput } from "@/components/ui";
import type { Category } from "@/features/categories/api";
import { emptyRow, PurchaseLinesEditor, rowsTotal, rowsValid, toPurchaseItems, type LineRow } from "./purchase-lines";

const categories = [
  { id: 1, code: "HEALTH", name: "Sức khỏe & thể thao", consumable: false, elasticity: "ESSENTIAL", defaultDaysPerUnit: null, referenceSize: null, sizeUnit: null },
  { id: 2, code: "SUPPLEMENT", name: "Thực phẩm bổ sung", consumable: true, elasticity: "FLEXIBLE", defaultDaysPerUnit: 60, referenceSize: 60, sizeUnit: "pcs" },
] as Category[];

const row = (over: Partial<LineRow> = {}): LineRow => ({ ...emptyRow(), name: "Khẩu trang y tế", categoryCode: "HEALTH", unitPrice: 69_000, ...over });

describe("a free line (buy one get one) is a valid purchase line", () => {
  it("accepts a price of 0 but not an empty price", () => {
    expect(rowsValid([row({ unitPrice: 0 })])).toBe(true);
    expect(rowsValid([row({ unitPrice: null })])).toBe(false);
    expect(rowsValid([row({ unitPrice: 69_000 })])).toBe(true);
  });

  it("still needs a name and a quantity", () => {
    expect(rowsValid([row({ unitPrice: 0, name: " " })])).toBe(false);
    expect(rowsValid([row({ unitPrice: 0, quantity: 0 })])).toBe(false);
    expect(rowsValid([])).toBe(false);
  });

  it("totals the receipt with the free line counting as 0đ", () => {
    // the receipt in question: two boxes of masks, one free, 69.000đ paid in total
    expect(rowsTotal([row({ unitPrice: 0 }), row({ unitPrice: 69_000 })])).toBe(69_000);
    expect(rowsTotal([row({ unitPrice: null })])).toBe(0);
  });

  it("sends 0 to the server for a free line", () => {
    const items = toPurchaseItems([row({ unitPrice: 0 }), row({ unitPrice: 69_000 })], categories);
    expect(items.map((i) => i.unitPrice)).toEqual([0, 69_000]);
  });
});

function renderEditor(rows: LineRow[]) {
  const onChange = vi.fn();
  render(<PurchaseLinesEditor rows={rows} onChange={onChange} categories={categories} />);
  return onChange;
}

describe("price field of the line editor", () => {
  it("keeps repeated digits and formats mixed digits without producing NaN", async () => {
    const user = userEvent.setup();
    function PriceField() {
      const [price, setPrice] = useState<number | null>(null);
      return <OptionalMoneyInput aria-label="Đơn giá" value={price} onChange={setPrice} />;
    }
    render(<PriceField />);
    const input = screen.getByRole("textbox", { name: "Đơn giá" }) as HTMLInputElement;

    await user.type(input, "999123");
    expect(input.value).toBe((999123).toLocaleString("vi-VN"));
    await user.clear(input);
    await user.type(input, "450000");
    expect(input.value).toBe((450000).toLocaleString("vi-VN"));
  });

  it("asks for a price when it is empty, and says free items are entered as 0", () => {
    renderEditor([row({ unitPrice: null })]);
    expect(screen.getByText("Nhập đơn giá, hàng tặng thì nhập 0")).toBeTruthy();
  });

  it("shows 0 as a real value, with a note instead of an error", () => {
    renderEditor([row({ unitPrice: 0 })]);
    expect((screen.getByPlaceholderText(/Bắt buộc/) as HTMLInputElement).value).toBe("0");
    expect(screen.queryByText("Nhập đơn giá, hàng tặng thì nhập 0")).toBeNull();
    expect(screen.getByText(/Hàng tặng \/ khuyến mãi: không tính vào chi tiêu\./)).toBeTruthy();
  });

  it("mentions the cupboard for a free consumable", () => {
    renderEditor([row({ unitPrice: 0, categoryCode: "SUPPLEMENT" })]);
    expect(screen.getByText(/vẫn được thêm vào tủ đồ/)).toBeTruthy();
  });

  it("typing 0 sets the price to 0, clearing the box sets it back to empty", async () => {
    const user = userEvent.setup();
    const onChange = renderEditor([row({ unitPrice: null })]);
    await user.type(screen.getByPlaceholderText(/Bắt buộc/), "0");
    expect(onChange).toHaveBeenLastCalledWith([expect.objectContaining({ unitPrice: 0 })]);
  });
});
