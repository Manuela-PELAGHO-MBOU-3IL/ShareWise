import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ code: string }> };

// Public: shows which group the link is for, even before logging in.
export async function GET(_request: Request, context: Context) {
  const { code } = await context.params;
  return forwardToBackend(`/invitations/${encodeURIComponent(code)}`);
}
