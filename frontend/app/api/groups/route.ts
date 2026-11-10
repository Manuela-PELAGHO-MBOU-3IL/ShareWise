import { NextRequest, connection } from "next/server";
import { forwardToBackend } from "@/lib/backend";

export async function GET() {
  await connection();
  return forwardToBackend("/groups");
}

export async function POST(request: NextRequest) {
  return forwardToBackend("/groups", { method: "POST", body: await request.text() });
}
