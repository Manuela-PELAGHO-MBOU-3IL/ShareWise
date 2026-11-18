import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ groupId: string }> };

export async function GET(_request: Request, context: Context) {
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/invitations`);
}

export async function POST(request: Request, context: Context) {
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}/invitations`, {
    method: "POST",
    body: await request.text(),
  });
}
