// Small helper that every page can reuse to call the backend through the Next.js BFF.
// The browser only talks to /api/... (same origin); app/api/[...path]/route.ts forwards the call to
// Spring Boot with the session token taken from the HttpOnly cookie.
//
//   const rates = await apiGet<RatesResult>("/currency/rates", { base: "EUR" });
//   await apiPost("/groups/123/notifications/read-all");
import { jsonRequest, readResponse } from "./http";

type Query = Record<string, string | number | undefined>;

export function apiUrl(path: string, query?: Query): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== "") {
      params.set(key, String(value));
    }
  }
  const search = params.toString();
  return `/api${path.startsWith("/") ? path : `/${path}`}${search ? `?${search}` : ""}`;
}

export async function apiGet<T>(path: string, query?: Query): Promise<T> {
  let response: Response;
  try {
    response = await fetch(apiUrl(path, query), { cache: "no-store" });
  } catch {
    throw new Error("The server cannot be reached. Please try again.");
  }
  return readResponse<T>(response);
}

export async function apiPost<T>(path: string, body?: unknown): Promise<T> {
  return readResponse<T>(await fetch(apiUrl(path), jsonRequest("POST", body)));
}
