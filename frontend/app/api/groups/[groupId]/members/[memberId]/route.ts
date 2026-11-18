import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ groupId: string; memberId: string }> };

const memberPath = (groupId: string, memberId: string) =>
  `/groups/${encodeURIComponent(groupId)}/members/${encodeURIComponent(memberId)}`;

export async function PUT(request: Request, context: Context) {
  const { groupId, memberId } = await context.params;
  return forwardToBackend(memberPath(groupId, memberId), { method: "PUT", body: await request.text() });
}

export async function DELETE(_request: Request, context: Context) {
  const { groupId, memberId } = await context.params;
  return forwardToBackend(memberPath(groupId, memberId), { method: "DELETE" });
}
