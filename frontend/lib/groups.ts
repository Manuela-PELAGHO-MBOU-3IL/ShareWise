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

async function readResponse<T>(response: Response): Promise<T> {
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.error ?? `Request failed (${response.status})`);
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

export async function addMember(groupId: string, displayName: string): Promise<Member> {
  const response = await fetch(`/api/groups/${groupId}/members`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ displayName }),
  });
  return readResponse<Member>(response);
}
