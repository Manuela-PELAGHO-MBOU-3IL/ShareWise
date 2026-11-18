import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ code: string }> };

export async function POST(_request: Request, context: Context) {
  const { code } = await context.params;
  return forwardToBackend(`/invitations/${encodeURIComponent(code)}/accept`, { method: "POST" });
}
