// Browser-side calls for accounts: sign-up, login, logout and profile.
// The session token never reaches the browser's JavaScript: the Next.js routes keep it
// in an HttpOnly cookie and pass it on to the backend.
import { jsonRequest, readResponse } from "./http";

export type Account = {
  id: string;
  email: string;
  displayName: string;
};

export async function register(email: string, displayName: string, password: string): Promise<Account> {
  return readResponse<Account>(await fetch("/api/auth/register", jsonRequest("POST", { email, displayName, password })));
}

export async function login(email: string, password: string): Promise<Account> {
  return readResponse<Account>(await fetch("/api/auth/login", jsonRequest("POST", { email, password })));
}

export async function logout(): Promise<void> {
  await fetch("/api/auth/logout", { method: "POST" });
}

export async function fetchMe(): Promise<Account> {
  return readResponse<Account>(await fetch("/api/auth/me", { cache: "no-store" }));
}

export async function renameMe(displayName: string): Promise<Account> {
  return readResponse<Account>(await fetch("/api/auth/me", jsonRequest("PUT", { displayName })));
}

export async function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  await readResponse<void>(await fetch("/api/auth/me/password", jsonRequest("PUT", { currentPassword, newPassword })));
}

// Only accept a local path after login (never send the user to another website).
export function safeNextPath(next: string | null): string {
  return next && next.startsWith("/") && !next.startsWith("//") ? next : "/groups";
}
