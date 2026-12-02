import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { Providers } from "@/app/providers";
import { AppShell } from "./app-shell";

const { replace, me, unreadCount, pathname } = vi.hoisted(() => ({
  replace: vi.fn(),
  me: vi.fn(),
  unreadCount: vi.fn(),
  pathname: { value: "/dashboard" },
}));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => pathname.value,
}));
vi.mock("@/features/auth/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/auth/api")>()),
  authApi: { me },
}));
vi.mock("@/features/notifications/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/notifications/api")>()),
  notificationsApi: { unreadCount },
}));
vi.mock("@/features/demo/time-travel-bar", () => ({ TimeTravelBar: () => <div>thanh tua</div> }));

function renderShell() {
  render(
    <Providers>
      <AppShell>
        <p>Nội dung riêng tư</p>
      </AppShell>
    </Providers>,
  );
}

describe("AppShell guard", () => {
  beforeEach(() => {
    replace.mockReset();
    me.mockReset().mockResolvedValue({ displayName: "Linh", demo: true, today: "2026-12-02", simulated: true });
    unreadCount.mockReset().mockResolvedValue({ count: 0 });
    pathname.value = "/dashboard";
    window.localStorage.clear();
  });

  it("sends a signed-out visitor to the login page, remembering the page", async () => {
    pathname.value = "/inventory/77";
    renderShell();
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/login?next=%2Finventory%2F77"));
  });

  it("shows nothing of the app and calls no API for a signed-out visitor", async () => {
    renderShell();
    await waitFor(() => expect(replace).toHaveBeenCalled());
    expect(screen.queryByText("Nội dung riêng tư")).toBeNull();
    expect(screen.queryByText("Tổng quan")).toBeNull();
    expect(me).not.toHaveBeenCalled();
    expect(unreadCount).not.toHaveBeenCalled();
  });

  it("keeps the account name and the sign-out button together at the bottom of the sidebar", async () => {
    window.localStorage.setItem("access_token", "token");
    renderShell();
    const sidebar = await screen.findByRole("complementary");
    expect(await within(sidebar).findByText("Linh")).toBeTruthy();
    expect(within(sidebar).getByRole("button", { name: "Đăng xuất" })).toBeTruthy();
    expect(within(screen.getByRole("banner")).queryByRole("button", { name: "Đăng xuất" })).toBeNull();
  });

  it("signing out forgets the token, empties the app and goes to the login page without a next page", async () => {
    window.localStorage.setItem("access_token", "token");
    renderShell();
    fireEvent.click(await screen.findByRole("button", { name: "Đăng xuất" }));

    expect(window.localStorage.getItem("access_token")).toBeNull();
    expect(replace).toHaveBeenCalledWith("/login");
    expect(replace).not.toHaveBeenCalledWith(expect.stringContaining("next="));
    await waitFor(() => expect(screen.queryByText("Nội dung riêng tư")).toBeNull());
    expect(await screen.findByText("Đã đăng xuất")).toBeTruthy();
  });

  it("shows the app and loads the user for a signed-in visitor", async () => {
    window.localStorage.setItem("access_token", "token");
    renderShell();
    expect(await screen.findByText("Nội dung riêng tư")).toBeTruthy();
    expect(screen.getByText("Tổng quan")).toBeTruthy();
    expect(replace).not.toHaveBeenCalled();
    await waitFor(() => expect(me).toHaveBeenCalledTimes(1));
  });
});
