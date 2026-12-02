import { describe, expect, it } from "vitest";
import { loginUrl, safeNext } from "./auth-redirect";

describe("loginUrl", () => {
  it("remembers the page the visitor asked for", () => {
    expect(loginUrl("/dashboard")).toBe("/login?next=%2Fdashboard");
    expect(loginUrl("/inventory/77")).toBe("/login?next=%2Finventory%2F77");
  });

  it("does not add a next page for the root or the login page itself", () => {
    expect(loginUrl("/")).toBe("/login");
    expect(loginUrl("")).toBe("/login");
    expect(loginUrl("/login")).toBe("/login");
  });
});

describe("safeNext", () => {
  it("accepts a path on this site", () => {
    expect(safeNext("/inventory/77")).toBe("/inventory/77");
    expect(safeNext("/savings")).toBe("/savings");
  });

  it("falls back to the dashboard when there is nothing to go back to", () => {
    expect(safeNext(null)).toBe("/dashboard");
    expect(safeNext("")).toBe("/dashboard");
    expect(safeNext(undefined)).toBe("/dashboard");
  });

  it.each(["//evil.example", "https://evil.example/x", "http://evil.example", "/\\evil.example", "javascript:alert(1)", "dashboard"])(
    "refuses %s so a crafted link cannot send the user to another site",
    (bad) => {
      expect(safeNext(bad)).toBe("/dashboard");
    },
  );

  it("never loops back to the login page", () => {
    expect(safeNext("/login")).toBe("/dashboard");
    expect(safeNext("/login?next=/x")).toBe("/dashboard");
  });
});
