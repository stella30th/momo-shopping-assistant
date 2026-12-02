const vnd = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND", maximumFractionDigits: 0 });
const date = new Intl.DateTimeFormat("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric" });

/** Amounts are whole VND (integers) from the API. */
export const formatVnd = (amount: number) => vnd.format(amount);

/** Accepts ISO date strings (yyyy-MM-dd) from the API. */
export const formatDate = (iso: string) => date.format(new Date(`${iso}T00:00:00`));

/** "2026-11" → "11/2026" */
export const formatMonth = (ym: string) => {
  const [y, m] = ym.split("-");
  return `${m}/${y}`;
};

/** Month string (yyyy-MM) of an ISO date. */
export const monthOf = (iso: string) => iso.slice(0, 7);

/** Adds n months to a yyyy-MM string. */
export const addMonths = (ym: string, n: number) => {
  const [y, m] = ym.split("-").map(Number);
  const d = new Date(Date.UTC(y, m - 1 + n, 1));
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}`;
};

/** Days until something runs out: "Còn khoảng 3 ngày" / "Quá 2 ngày". Words, not "~", which many fonts draw like a dash. */
export const formatDaysLeft = (days: number) => (days >= 0 ? `Còn khoảng ${days} ngày` : `Quá ${-days} ngày`);
