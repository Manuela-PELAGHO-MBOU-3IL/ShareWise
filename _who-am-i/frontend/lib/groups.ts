// Types and browser-side API calls for the groups module.
// The browser only talks to the Next.js routes in app/api/groups (BFF pattern).

export type Member = {
  id: string;
  displayName: string;
  role: "ADMIN" | "MEMBER";
};

export type Group = {
  id: string;
  name: string;
  currency: string;
  members: Member[];
};

// Error that keeps the HTTP status, so pages can tell "not found" apart from real failures.
export class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
  }
}

async function readResponse<T>(response: Response): Promise<T> {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new ApiError(data.error ?? `Request failed (${response.status})`, response.status);
  }
  return data as T;
}

export async function fetchGroups(): Promise<Group[]> {
  return readResponse<Group[]>(await fetch("/api/groups", { cache: "no-store" }));
}

export async function fetchGroup(groupId: string): Promise<Group> {
  return readResponse<Group>(await fetch(`/api/groups/${groupId}`, { cache: "no-store" }));
}

export async function createGroup(name: string, currency: string, creatorName: string): Promise<Group> {
  const response = await fetch("/api/groups", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ name, currency, creatorName }),
  });
  return readResponse<Group>(response);
}

// Member-management calls say who is acting (see lib/identity.ts).
function actingHeaders(actorId: string) {
  return { "Content-Type": "application/json", "X-Member-Id": actorId };
}

export async function addMember(groupId: string, actorId: string, displayName: string): Promise<Member> {
  const response = await fetch(`/api/groups/${groupId}/members`, {
    method: "POST",
    headers: actingHeaders(actorId),
    body: JSON.stringify({ displayName }),
  });
  return readResponse<Member>(response);
}

export async function changeMemberRole(
  groupId: string,
  actorId: string,
  memberId: string,
  role: Member["role"],
): Promise<Member> {
  const response = await fetch(`/api/groups/${groupId}/members/${memberId}/role`, {
    method: "PUT",
    headers: actingHeaders(actorId),
    body: JSON.stringify({ role }),
  });
  return readResponse<Member>(response);
}

export async function removeMember(groupId: string, actorId: string, memberId: string): Promise<void> {
  const response = await fetch(`/api/groups/${groupId}/members/${memberId}`, {
    method: "DELETE",
    headers: actingHeaders(actorId),
  });
  await readResponse<unknown>(response);
}
