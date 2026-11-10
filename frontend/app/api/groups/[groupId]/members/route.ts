import { NextRequest } from "next/server";
import { forwardToBackend } from "@/lib/backend";

export async function POST(request: NextRequest, context: { params: Promise<{ groupId: string }> }) {
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/members`, {
    method: "POST",
    body: await request.text(),
  });
}
