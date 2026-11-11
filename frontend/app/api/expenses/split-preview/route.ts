import { NextRequest } from "next/server";
import { forwardToBackend } from "@/lib/backend";

export async function POST(request: NextRequest) {
  return forwardToBackend("/expenses/split-preview", {
    method: "POST",
    body: await request.text(),
  });
}
