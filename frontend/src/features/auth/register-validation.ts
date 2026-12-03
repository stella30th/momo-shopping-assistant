export type RegisterForm = { displayName: string; email: string; password: string; confirmPassword: string };
export type RegisterErrors = Partial<Record<keyof RegisterForm, string>>;

// Same limits as the backend RegisterRequest (AuthDtos): name <= 100, password 8..100. Email column is VARCHAR(255).
export const NAME_MAX = 100;
export const PASSWORD_MIN = 8;
export const PASSWORD_MAX = 100;
export const EMAIL_MAX = 255;

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** Checks the form before anything is sent. Returns one message per bad field; empty when the form is fine. */
export function validateRegister(form: RegisterForm): RegisterErrors {
  const errors: RegisterErrors = {};

  const name = form.displayName.trim();
  if (!name) errors.displayName = "Vui lòng nhập họ tên";
  else if (name.length > NAME_MAX) errors.displayName = `Họ tên tối đa ${NAME_MAX} ký tự`;

  const email = form.email.trim();
  if (!email) errors.email = "Vui lòng nhập email";
  else if (email.length > EMAIL_MAX || !EMAIL_PATTERN.test(email)) errors.email = "Email không hợp lệ, ví dụ: ten@gmail.com";

  // Passwords are never trimmed: spaces are part of the password.
  if (!form.password) errors.password = "Vui lòng nhập mật khẩu";
  else if (form.password.length < PASSWORD_MIN) errors.password = `Mật khẩu cần ít nhất ${PASSWORD_MIN} ký tự`;
  else if (form.password.length > PASSWORD_MAX) errors.password = `Mật khẩu tối đa ${PASSWORD_MAX} ký tự`;

  if (!form.confirmPassword) errors.confirmPassword = "Vui lòng nhập lại mật khẩu";
  else if (form.confirmPassword !== form.password) errors.confirmPassword = "Hai mật khẩu chưa khớp";

  return errors;
}
