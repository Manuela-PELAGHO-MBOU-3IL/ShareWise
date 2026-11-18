import { openSession } from "@/lib/backend";

export async function POST(request: Request) {
  return openSession("/auth/register", request);
}
