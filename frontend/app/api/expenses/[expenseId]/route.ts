import { NextRequest } from "next/server";
import { forwardToBackend } from "@/lib/backend";

type Context = { params: Promise<{ expenseId: string }> };

export async function GET(_request: NextRequest, context: Context) {
  const { expenseId } = await context.params;
  return forwardToBackend(`/expenses/${encodeURIComponent(expenseId)}`);
}

export async function PUT(request: NextRequest, context: Context) {
  const { expenseId } = await context.params;
  return forwardToBackend(`/expenses/${encodeURIComponent(expenseId)}`, {
    method: "PUT",
    body: await request.text(),
  });
}

export async function DELETE(_request: NextRequest, context: Context) {
  const { expenseId } = await context.params;
  return forwardToBackend(`/expenses/${encodeURIComponent(expenseId)}`, { method: "DELETE" });
}
