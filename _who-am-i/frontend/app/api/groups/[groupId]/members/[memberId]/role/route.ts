import { actingMemberHeader, forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ groupId: string; memberId: string }> };

export async function PUT(request: Request, context: Context) {
  const { groupId, memberId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/members/${encodeURIComponent(memberId)}/role`, {
    method: "PUT",
    headers: actingMemberHeader(request),
    body: await request.text(),
  });
}
