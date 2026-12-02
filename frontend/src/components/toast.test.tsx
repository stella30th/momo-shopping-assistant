import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ToastProvider, useToast } from "./toast";

function Trigger({ message, kind }: { message: string; kind?: "success" | "error" }) {
  const toast = useToast();
  return <button onClick={() => toast(message, kind)}>go {message}</button>;
}

describe("toast", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("shows a message and removes it after 4 seconds", () => {
    render(
      <ToastProvider>
        <Trigger message="Đã lưu" />
      </ToastProvider>,
    );
    fireEvent.click(screen.getByText("go Đã lưu"));
    expect(screen.getAllByText("Đã lưu").length).toBe(1);

    act(() => void vi.advanceTimersByTime(3900));
    expect(screen.queryByText("Đã lưu")).not.toBeNull();
    act(() => void vi.advanceTimersByTime(200));
    expect(screen.queryByText("Đã lưu")).toBeNull();
  });

  it("can be closed by hand", () => {
    render(
      <ToastProvider>
        <Trigger message="Xong" />
      </ToastProvider>,
    );
    fireEvent.click(screen.getByText("go Xong"));
    fireEvent.click(screen.getByLabelText("Đóng thông báo"));
    expect(screen.queryByText("Xong")).toBeNull();
  });

  it("keeps at most three toasts, dropping the oldest", () => {
    function Many() {
      const toast = useToast();
      return (
        <button
          onClick={() => {
            ["a", "b", "c", "d"].forEach((m) => toast(`msg-${m}`));
          }}
        >
          many
        </button>
      );
    }
    render(
      <ToastProvider>
        <Many />
      </ToastProvider>,
    );
    fireEvent.click(screen.getByText("many"));
    expect(screen.queryByText("msg-a")).toBeNull();
    expect(screen.getByText("msg-d")).toBeTruthy();
    expect(screen.getAllByText(/^msg-/).length).toBe(3);
  });

  it("is announced politely to screen readers", () => {
    render(
      <ToastProvider>
        <span />
      </ToastProvider>,
    );
    expect(screen.getByRole("status").getAttribute("aria-live")).toBe("polite");
  });

  it("throws a clear error outside the provider", () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => {});
    expect(() => render(<Trigger message="x" />)).toThrow(/ToastProvider/);
    spy.mockRestore();
  });
});
