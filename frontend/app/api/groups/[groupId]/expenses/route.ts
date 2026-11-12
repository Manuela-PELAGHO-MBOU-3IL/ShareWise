import { NextRequest } from "next/server";
import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ groupId: string }> };

export async function GET(_request: NextRequest, context: Context) {
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/expenses`);
}

export async function POST(request: NextRequest, context: Context) {
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/expenses`, {
    method: "POST",
    body: await request.text(),
  });
}
