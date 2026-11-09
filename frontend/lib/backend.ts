import { NextResponse } from "next/server";

const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

/**
 * Server-side helper for the BFF routes in app/api.
 * Forwards a request to the Spring Boot backend and returns its answer unchanged.
 */
export async function forwardToBackend(path: string, init?: RequestInit): Promise<NextResponse> {
  try {
    const response = await fetch(`${BACKEND_URL}${path}`, {
      ...init,
      headers: { "Content-Type": "application/json" },
      cache: "no-store",
    });
    const body = await response.text();
    return new NextResponse(body, {
      status: response.status,
      headers: { "Content-Type": response.headers.get("Content-Type") ?? "application/json" },
    });
  } catch (error) {
    console.error("Backend unreachable:", error);
    return NextResponse.json({ error: "Backend unreachable" }, { status: 502 });
  }
}
