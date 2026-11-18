import { forwardToBackend } from "@/lib/backend";

export async function PUT(request: Request) {
  return forwardToBackend("/auth/me/password", { method: "PUT", body: await request.text() });
}
