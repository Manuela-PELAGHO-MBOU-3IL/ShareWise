import { NextResponse } from "next/server";
import { SESSION_COOKIE, forwardToBackend } from "@/lib/backend";

// Ends the session in the backend and removes the cookie.
export async function POST() {
  await forwardToBackend("/auth/logout", { method: "POST" });
  const response = new NextResponse(null, { status: 204 });
  response.cookies.delete(SESSION_COOKIE);
  return response;
}
