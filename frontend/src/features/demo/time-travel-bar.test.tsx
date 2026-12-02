import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { Providers } from "@/app/providers";
import { TimeTravelBar } from "./time-travel-bar";

const { me, reloadSampleData } = vi.hoisted(() => ({ me: vi.fn(), reloadSampleData: vi.fn() }));

vi.mock("@/features/auth/use-me", () => ({ useMe: () => me() }));
vi.mock("./api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("./api")>()),
  demoApi: { timeTravel: vi.fn(), resetTime: vi.fn(), reloadSampleData },
}));

const demoUser = { data: { demo: true, today: "2026-12-02", simulated: true } };
const realUser = { data: { demo: false, today: "2026-12-02", simulated: false } };

function renderBar() {
  render(
    <Providers>
      <TimeTravelBar />
    </Providers>,
  );
}

describe("TimeTravelBar", () => {
  beforeEach(() => {
    reloadSampleData.mockReset().mockResolvedValue({ today: "2026-12-02", simulated: true, newNotifications: 3 });
    vi.restoreAllMocks();
  });

  it("marks the demo account as sample data and offers to reload it", () => {
    me.mockReturnValue(demoUser);
    renderBar();
    expect(screen.getByText("Dữ liệu mẫu")).toBeTruthy();
    expect(screen.getByRole("button", { name: "Nạp lại dữ liệu mẫu" })).toBeTruthy();
    expect(screen.getByRole("button", { name: "Về ngày gốc" })).toBeTruthy();
  });

  it("shows neither the label nor the reload button for a real account", () => {
    me.mockReturnValue(realUser);
    renderBar();
    expect(screen.queryByText("Dữ liệu mẫu")).toBeNull();
    expect(screen.queryByRole("button", { name: "Nạp lại dữ liệu mẫu" })).toBeNull();
  });

  it("reloads only after the user confirms, then says so", async () => {
    me.mockReturnValue(demoUser);
    const confirm = vi.spyOn(window, "confirm").mockReturnValueOnce(false).mockReturnValueOnce(true);
    renderBar();
    const user = userEvent.setup();

    await user.click(screen.getByRole("button", { name: "Nạp lại dữ liệu mẫu" }));
    expect(reloadSampleData).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Nạp lại dữ liệu mẫu" }));
    await waitFor(() => expect(reloadSampleData).toHaveBeenCalledTimes(1));
    await screen.findByText("Đã nạp lại dữ liệu mẫu");
    expect(confirm).toHaveBeenCalledTimes(2);
  });
});
