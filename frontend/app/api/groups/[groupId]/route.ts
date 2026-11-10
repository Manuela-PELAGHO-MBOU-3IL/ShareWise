import { connection } from "next/server";
import { forwardToBackend } from "@/lib/backend";

export async function GET(_request: Request, context: { params: Promise<{ groupId: string }> }) {
  await connection();
  const { groupId } = await context.params;
  return forwardToBackend(`/groups/${encodeURIComponent(groupId)}`);
}
