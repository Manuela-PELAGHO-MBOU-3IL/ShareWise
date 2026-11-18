import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ groupId: string; code: string }> };

export async function DELETE(_request: Request, context: Context) {
  const { groupId, code } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/invitations/${encodeURIComponent(code)}`, {
    method: "DELETE",
  });
}
