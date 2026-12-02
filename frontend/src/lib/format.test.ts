import { describe, expect, it } from "vitest";
import { addMonths, formatDate, formatDaysLeft, formatMonth, formatVnd, monthOf } from "./format";

describe("format", () => {
  it("formats whole VND with dot separators", () => {
    expect(formatVnd(1234567).replace(/\s| /g, "")).toBe("1.234.567₫");
    expect(formatVnd(0).replace(/\s| /g, "")).toBe("0₫");
  });

  it("formats ISO dates as dd/MM/yyyy", () => {
    expect(formatDate("2026-12-05")).toBe("05/12/2026");
  });

  it("formats and shifts months", () => {
    expect(formatMonth("2026-11")).toBe("11/2026");
    expect(monthOf("2026-12-02")).toBe("2026-12");
    expect(addMonths("2026-11", 3)).toBe("2027-02");
    expect(addMonths("2026-01", -1)).toBe("2025-12");
  });

  describe("formatDaysLeft", () => {
    it("says khoảng instead of using ~, which fonts draw like a dash", () => {
      expect(formatDaysLeft(3)).toBe("Còn khoảng 3 ngày");
      expect(formatDaysLeft(0)).toBe("Còn khoảng 0 ngày");
      expect(formatDaysLeft(3)).not.toContain("~");
    });

    it("counts days past the date", () => {
      expect(formatDaysLeft(-2)).toBe("Quá 2 ngày");
    });
  });
});
