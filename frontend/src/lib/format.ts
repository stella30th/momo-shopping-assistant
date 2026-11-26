const vnd = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND", maximumFractionDigits: 0 });
const date = new Intl.DateTimeFormat("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric" });

/** Amounts are whole VND (integers) from the API. */
export const formatVnd = (amount: number) => vnd.format(amount);

/** Accepts ISO date strings (yyyy-MM-dd) from the API. */
export const formatDate = (iso: string) => date.format(new Date(`${iso}T00:00:00`));
