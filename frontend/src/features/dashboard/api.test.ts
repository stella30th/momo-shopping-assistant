import { describe, expect, it } from "vitest";
import { relativeDays } from "./api";

describe("relativeDays", () => {
  it.each([
    [0, "hôm nay"],
    [1, "ngày mai"],
    [3, "còn 3 ngày"],
    [-2, "quá 2 ngày"],
  ])("%i → %s", (days, text) => {
    expect(relativeDays(days)).toBe(text);
  });
});
