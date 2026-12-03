import { describe, expect, it } from "vitest";
import { validateRegister, type RegisterForm } from "./register-validation";

const valid: RegisterForm = { displayName: "Linh Nguyễn", email: "linh@gmail.com", password: "matkhau123", confirmPassword: "matkhau123" };
const check = (patch: Partial<RegisterForm>) => validateRegister({ ...valid, ...patch });

describe("validateRegister", () => {
  it("accepts a complete, matching form", () => {
    expect(validateRegister(valid)).toEqual({});
  });

  it("requires a name, ignoring spaces around it", () => {
    expect(check({ displayName: "" }).displayName).toBeTruthy();
    expect(check({ displayName: "   " }).displayName).toBeTruthy();
    expect(check({ displayName: " An " }).displayName).toBeUndefined();
  });

  it("limits the name to 100 characters like the server", () => {
    expect(check({ displayName: "a".repeat(100) }).displayName).toBeUndefined();
    expect(check({ displayName: "a".repeat(101) }).displayName).toBeTruthy();
  });

  it.each(["", "linh", "linh@", "@gmail.com", "linh@gmail", "li nh@gmail.com", "linh@@gmail.com"])("rejects the email %j", (email) => {
    expect(check({ email }).email).toBeTruthy();
  });

  it("accepts an email with surrounding spaces, which the form trims before sending", () => {
    expect(check({ email: "  linh@gmail.com " }).email).toBeUndefined();
  });

  it("requires a password of 8 to 100 characters", () => {
    expect(check({ password: "", confirmPassword: "" }).password).toBeTruthy();
    expect(check({ password: "1234567", confirmPassword: "1234567" }).password).toMatch(/ít nhất 8/);
    expect(check({ password: "12345678", confirmPassword: "12345678" }).password).toBeUndefined();
    expect(check({ password: "a".repeat(100), confirmPassword: "a".repeat(100) }).password).toBeUndefined();
    expect(check({ password: "a".repeat(101), confirmPassword: "a".repeat(101) }).password).toMatch(/tối đa 100/);
  });

  it("does not trim the password", () => {
    expect(check({ password: "       1", confirmPassword: "       1" }).password).toBeUndefined();
  });

  it("asks for the password again and checks the two match", () => {
    expect(check({ confirmPassword: "" }).confirmPassword).toBeTruthy();
    expect(check({ confirmPassword: "matkhau124" }).confirmPassword).toMatch(/chưa khớp/);
  });

  it("reports every bad field at once", () => {
    expect(Object.keys(validateRegister({ displayName: "", email: "x", password: "1", confirmPassword: "2" })).sort()).toEqual([
      "confirmPassword",
      "displayName",
      "email",
      "password",
    ]);
  });
});
