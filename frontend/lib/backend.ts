import { cookies } from "next/headers";
import { NextResponse } from "next/server";

const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

export const SESSION_COOKIE = "sw_session";
const SESSION_MAX_AGE = 60 * 60 * 24 * 30; // 30 days, like the backend session

/**
 * Server-side helper for the BFF routes in app/api.
 * Forwards a request to the Spring Boot backend and returns its answer unchanged.
 * The session token from the HttpOnly cookie is sent as "Authorization: Bearer <token>".
 */
export async function forwardToBackend(
  path: string,
  init?: RequestInit & { headers?: Record<string, string> },
): Promise<NextResponse> {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  try {
    const response = await fetch(`${BACKEND_URL}${path}`, {
      ...init,
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...init?.headers,
      },
      cache: "no-store",
    });
    const answer =
      response.status === 204
        ? new NextResponse(null, { status: 204 })
        : new NextResponse(await response.text(), {
            status: response.status,
            headers: { "Content-Type": response.headers.get("Content-Type") ?? "application/json" },
          });
    // Expired or unknown session: forget the cookie, so the next page load goes to the login page.
    if (response.status === 401 && token) {
      answer.cookies.delete(SESSION_COOKIE);
    }
    return answer;
  } catch (error) {
    console.error("Backend unreachable:", error);
    return NextResponse.json({ error: "Backend unreachable" }, { status: 502 });
  }
}

// Sign-up and login: the backend answers { token, account }. The token goes into the
// HttpOnly cookie (JavaScript in the page cannot read it); only the account is sent to the browser.
export async function openSession(path: string, request: Request): Promise<NextResponse> {
  const answer = await forwardToBackend(path, { method: "POST", body: await request.text() });
  if (!answer.ok) {
    return answer;
  }
  const { token, account } = await answer.json();
  const response = NextResponse.json(account, { status: answer.status });
  response.cookies.set(SESSION_COOKIE, token, {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge: SESSION_MAX_AGE,
  });
  return response;
}
