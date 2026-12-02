import { useMutation } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Providers } from "./providers";

function Save({ meta, fail }: { meta?: { successMessage: string }; fail?: boolean }) {
  const m = useMutation({
    mutationFn: async () => {
      if (fail) throw new Error("boom");
    },
    meta,
  });
  return <button onClick={() => m.mutate()}>save</button>;
}

describe("Providers: success toast from mutation meta", () => {
  it("shows the successMessage when the mutation succeeds", async () => {
    render(
      <Providers>
        <Save meta={{ successMessage: "Đã lưu giao dịch" }} />
      </Providers>,
    );
    fireEvent.click(screen.getByText("save"));
    await waitFor(() => expect(screen.getByText("Đã lưu giao dịch")).toBeTruthy());
  });

  it("shows nothing for a mutation without a message", async () => {
    render(
      <Providers>
        <Save />
      </Providers>,
    );
    fireEvent.click(screen.getByText("save"));
    await new Promise((r) => setTimeout(r, 50));
    expect(screen.getByRole("status").textContent).toBe("");
  });

  it("shows nothing when the mutation fails", async () => {
    render(
      <Providers>
        <Save meta={{ successMessage: "Đã lưu" }} fail />
      </Providers>,
    );
    fireEvent.click(screen.getByText("save"));
    await new Promise((r) => setTimeout(r, 50));
    expect(screen.queryByText("Đã lưu")).toBeNull();
  });
});
