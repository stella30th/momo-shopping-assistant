import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Loading, SkeletonList } from "./skeleton";

describe("skeleton", () => {
  it("announces loading once to screen readers", () => {
    render(<SkeletonList count={3} />);
    const region = screen.getByRole("status");
    expect(region.getAttribute("aria-busy")).toBe("true");
    expect(region.textContent).toContain("Đang tải…");
  });

  it("renders the requested number of placeholder cards", () => {
    const { container } = render(<SkeletonList count={4} lines={1} />);
    // each card = 1 title line + 1 text line, all hidden from assistive tech
    expect(container.querySelectorAll("[aria-hidden]").length).toBe(8);
  });

  it("uses a custom label", () => {
    render(<Loading label="Đang tính…">x</Loading>);
    expect(screen.getByText("Đang tính…")).toBeTruthy();
  });
});
