import { forwardToBackend } from "@/lib/backend";

export async function GET() {
  return forwardToBackend("/auth/me");
}

export async function PUT(request: Request) {
  return forwardToBackend("/auth/me", { method: "PUT", body: await request.text() });
}
