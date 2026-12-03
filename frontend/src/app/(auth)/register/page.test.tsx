import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api";
import { ToastProvider } from "@/components/toast";
import RegisterPage from "./page";

const { replace, register, setOpeningBalance } = vi.hoisted(() => ({ replace: vi.fn(), register: vi.fn(), setOpeningBalance: vi.fn() }));

vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));
vi.mock("@/features/auth/api", async (importOriginal) => ({
  ...(await importOriginal<typeof import("@/features/auth/api")>()),
  authApi: { register, setOpeningBalance },
}));

const SESSION = { accessToken: "jwt-moi", user: { id: 7, email: "linh@gmail.com", displayName: "Linh", demo: false } };

let client: QueryClient;
function renderPage() {
  client = new QueryClient();
  render(
    <ToastProvider>
      <QueryClientProvider client={client}>
        <RegisterPage />
      </QueryClientProvider>
    </ToastProvider>,
  );
}

async function fill(user: ReturnType<typeof userEvent.setup>, v: { name?: string; email?: string; password?: string; confirm?: string }) {
  if (v.name !== undefined) await user.type(screen.getByLabelText("Họ tên"), v.name);
  if (v.email !== undefined) await user.type(screen.getByLabelText("Email"), v.email);
  if (v.password !== undefined) await user.type(screen.getByLabelText("Mật khẩu"), v.password);
  if (v.confirm !== undefined) await user.type(screen.getByLabelText("Xác nhận mật khẩu"), v.confirm);
}

const submit = (user: ReturnType<typeof userEvent.setup>) => user.click(screen.getByRole("button", { name: "Đăng ký" }));

describe("RegisterPage", () => {
  beforeEach(() => {
    replace.mockReset();
    register.mockReset().mockResolvedValue(SESSION);
    setOpeningBalance.mockReset().mockResolvedValue({});
    window.localStorage.clear();
    window.history.pushState({}, "", "/register");
  });

  it("has the four fields and a link back to the login page", () => {
    renderPage();
    for (const label of ["Họ tên", "Email", "Mật khẩu", "Xác nhận mật khẩu"]) expect(screen.getByLabelText(label)).toBeTruthy();
    expect(screen.getByRole("link", { name: "Đăng nhập" }).getAttribute("href")).toBe("/login");
  });

  it("sets no opening balance when the optional box is left empty", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/dashboard"));
    expect(setOpeningBalance).not.toHaveBeenCalled();
  });

  it("saves the balance typed in the optional box, after the account exists", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await user.type(screen.getByLabelText("Số dư hiện có (không bắt buộc)"), "5000000");
    expect((screen.getByLabelText("Số dư hiện có (không bắt buộc)") as HTMLInputElement).value).toBe("5.000.000");
    await submit(user);

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/dashboard"));
    expect(setOpeningBalance).toHaveBeenCalledWith(5_000_000);
    expect(register.mock.invocationCallOrder[0]).toBeLessThan(setOpeningBalance.mock.invocationCallOrder[0]);
  });

  it("still opens the app and says so when the balance could not be saved", async () => {
    setOpeningBalance.mockRejectedValue(new ApiError(500, undefined, "Lỗi"));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await user.type(screen.getByLabelText("Số dư hiện có (không bắt buộc)"), "5000000");
    await submit(user);

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/dashboard"));
    expect(window.localStorage.getItem("access_token")).toBe("jwt-moi");
    expect(await screen.findByText(/chưa lưu được số dư đầu kỳ/)).toBeTruthy();
  });

  it("does not ask for the balance when registration fails", async () => {
    register.mockRejectedValue(new ApiError(409, "EMAIL_TAKEN", "Email đã được sử dụng"));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await user.type(screen.getByLabelText("Số dư hiện có (không bắt buộc)"), "5000000");
    await submit(user);
    await screen.findByText(/Email này đã được đăng ký/);
    expect(setOpeningBalance).not.toHaveBeenCalled();
  });

  it("lets the visitor show and hide each password with an eye button", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { password: "matkhau123", confirm: "matkhau123" });
    const password = screen.getByLabelText("Mật khẩu") as HTMLInputElement;
    const confirm = screen.getByLabelText("Xác nhận mật khẩu") as HTMLInputElement;
    expect(password.type).toBe("password");

    const [eye1, eye2] = screen.getAllByRole("button", { name: "Hiện mật khẩu" });
    await user.click(eye1);
    expect(password.type).toBe("text");
    expect(password.value).toBe("matkhau123");
    expect(confirm.type).toBe("password"); // each box has its own button

    await user.click(eye2);
    expect(confirm.type).toBe("text");
    await user.click(screen.getAllByRole("button", { name: "Ẩn mật khẩu" })[0]);
    expect(password.type).toBe("password");
  });

  it("keeps the page the visitor asked for in the link back to login", async () => {
    window.history.pushState({}, "", "/register?next=%2Finventory%2F77");
    renderPage();
    await waitFor(() =>
      expect(screen.getByRole("link", { name: "Đăng nhập" }).getAttribute("href")).toBe("/login?next=%2Finventory%2F77"),
    );
  });

  it("shows a message under each bad field and sends nothing", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: " ", email: "khong-phai-email", password: "123", confirm: "456" });
    await submit(user);

    expect(screen.getByText("Vui lòng nhập họ tên")).toBeTruthy();
    expect(screen.getByText(/Email không hợp lệ/)).toBeTruthy();
    expect(screen.getByText(/ít nhất 8 ký tự/)).toBeTruthy();
    expect(screen.getByText("Hai mật khẩu chưa khớp")).toBeTruthy();
    expect(screen.getByLabelText("Email").getAttribute("aria-invalid")).toBe("true");
    expect(register).not.toHaveBeenCalled();
  });

  it("shows nothing wrong before the first attempt to submit", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { email: "x" });
    expect(screen.queryByRole("alert")).toBeNull();
  });

  it("registers, stores the token and opens the dashboard", async () => {
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "  Linh  ", email: " linh@gmail.com ", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/dashboard"));
    expect(register).toHaveBeenCalledWith("linh@gmail.com", "matkhau123", "Linh");
    expect(window.localStorage.getItem("access_token")).toBe("jwt-moi");
  });

  it("goes back to the page the visitor first asked for", async () => {
    window.history.pushState({}, "", "/register?next=%2Finventory%2F77");
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/inventory/77"));
  });

  it("will not follow a next page that points to another site", async () => {
    window.history.pushState({}, "", "/register?next=https%3A%2F%2Fevil.example");
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/dashboard"));
  });

  it("drops cached data so the new account never sees the previous one", async () => {
    const user = userEvent.setup();
    renderPage();
    client.setQueryData(["me"], { displayName: "Người dùng trước" });
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    await waitFor(() => expect(replace).toHaveBeenCalled());
    expect(client.getQueryData(["me"])).toBeUndefined();
  });

  it("disables the button while sending, so it cannot be submitted twice", async () => {
    let finish: (v: unknown) => void = () => {};
    register.mockReturnValue(new Promise((resolve) => (finish = resolve)));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);

    const button = await screen.findByRole("button", { name: /Đang tạo tài khoản/ });
    expect((button as HTMLButtonElement).disabled).toBe(true);
    await user.click(button);
    expect(register).toHaveBeenCalledTimes(1);

    finish(SESSION);
    await waitFor(() => expect(replace).toHaveBeenCalled());
  });

  it("says when the email is already used, keeps the form and stores no token", async () => {
    register.mockRejectedValue(new ApiError(409, "EMAIL_TAKEN", "Email đã được sử dụng"));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);

    expect(await screen.findByText(/Email này đã được đăng ký/)).toBeTruthy();
    expect(screen.getByLabelText("Email").getAttribute("aria-invalid")).toBe("true");
    expect((screen.getByLabelText("Họ tên") as HTMLInputElement).value).toBe("Linh");
    expect((screen.getByRole("button", { name: "Đăng ký" }) as HTMLButtonElement).disabled).toBe(false);
    expect(window.localStorage.getItem("access_token")).toBeNull();
    expect(replace).not.toHaveBeenCalled();

    // Changing the address clears the message.
    await user.type(screen.getByLabelText("Email"), "x");
    expect(screen.queryByText(/Email này đã được đăng ký/)).toBeNull();
  });

  it("shows the server's message for other errors", async () => {
    register.mockRejectedValue(new ApiError(400, "VALIDATION_FAILED", "Dữ liệu không hợp lệ"));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    expect(await screen.findByText("Dữ liệu không hợp lệ")).toBeTruthy();
  });

  it("explains a lost connection in plain words", async () => {
    register.mockRejectedValue(new TypeError("Failed to fetch"));
    const user = userEvent.setup();
    renderPage();
    await fill(user, { name: "Linh", email: "linh@gmail.com", password: "matkhau123", confirm: "matkhau123" });
    await submit(user);
    expect(await screen.findByText(/Không kết nối được máy chủ/)).toBeTruthy();
  });
});
