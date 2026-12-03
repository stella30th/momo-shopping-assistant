/** Where to send someone who is not signed in, remembering the page they asked for. */
export const loginUrl = (path: string) =>
  path && path !== "/" && !path.startsWith("/login") ? `/login?next=${encodeURIComponent(path)}` : "/login";

/**
 * The page to open after signing in. Only a path on this site is accepted, so a crafted link such as
 * /login?next=//evil.example or ?next=https://evil.example cannot bounce a user to another site.
 */
export const safeNext = (value: string | null | undefined, fallback = "/dashboard") =>
  value && /^\/(?![/\\])[^\\]*$/.test(value) && !value.startsWith("/login") && !value.startsWith("/register") ? value : fallback;

/**
 * Link between the login and register pages that keeps the page the visitor first asked for,
 * so the choice of "sign in" or "sign up" still ends on that page.
 */
export const authPageUrl = (page: "login" | "register", next: string | null | undefined) => {
  const target = safeNext(next, "");
  return target ? `/${page}?next=${encodeURIComponent(target)}` : `/${page}`;
};
