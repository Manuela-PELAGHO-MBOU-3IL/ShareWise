// Shared helpers for browser-side API calls (the browser only talks to the Next.js routes in app/api).

// Error that keeps the HTTP status, so pages can tell "not found" or "forbidden" apart from real failures.
export class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
  }
}

const PUBLIC_PAGES = ["/login", "/register", "/invite"];

// Reads a JSON answer or throws an ApiError.
// A 401 means the session is missing or expired: the user is sent to the login page,
// unless the page itself is public (login form, invitation page).
export async function readResponse<T>(response: Response): Promise<T> {
  if (response.status === 204) {
    return undefined as T;
  }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401 && typeof window !== "undefined") {
      const path = window.location.pathname;
      if (!PUBLIC_PAGES.some((page) => path.startsWith(page))) {
        window.location.assign(`/login?next=${encodeURIComponent(path + window.location.search)}`);
      }
    }
    throw new ApiError(data.error ?? `Request failed (${response.status})`, response.status);
  }
  return data as T;
}

export function jsonRequest(method: string, body?: unknown): RequestInit {
  return {
    method,
    headers: { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  };
}
