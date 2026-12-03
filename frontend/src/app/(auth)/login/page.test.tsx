import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import LoginPage from "./page";

vi.mock("next/navigation", () => ({ useRouter: () => ({ replace: vi.fn() }) }));

describe("LoginPage", () => {
  beforeEach(() => window.history.pushState({}, "", "/login"));

  it("links to the register page", () => {
    render(<LoginPage />);
    expect(screen.getByRole("link", { name: "Tạo tài khoản" }).getAttribute("href")).toBe("/register");
  });

  it("keeps the page the visitor asked for in the register link", async () => {
    window.history.pushState({}, "", "/login?next=%2Fsavings");
    render(<LoginPage />);
    await waitFor(() =>
      expect(screen.getByRole("link", { name: "Tạo tài khoản" }).getAttribute("href")).toBe("/register?next=%2Fsavings"),
    );
  });

  it("still offers the demo account", () => {
    render(<LoginPage />);
    expect(screen.getByRole("button", { name: "Vào tài khoản demo" })).toBeTruthy();
  });

  it("can show the typed password with the eye button", () => {
    render(<LoginPage />);
    const password = screen.getByPlaceholderText("Mật khẩu") as HTMLInputElement;
    expect(password.type).toBe("password");
    fireEvent.click(screen.getByRole("button", { name: "Hiện mật khẩu" }));
    expect(password.type).toBe("text");
    fireEvent.click(screen.getByRole("button", { name: "Ẩn mật khẩu" }));
    expect(password.type).toBe("password");
  });
});
