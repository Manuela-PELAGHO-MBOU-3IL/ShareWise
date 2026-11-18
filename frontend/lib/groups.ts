// Types and browser-side API calls for the groups module.
// The browser only talks to the Next.js routes in app/api/groups (BFF pattern).
import { ApiError, jsonRequest, readResponse } from "./http";

export { ApiError };

export type Member = {
  id: string;
  displayName: string;
  role: "ADMIN" | "MEMBER";
  hasAccount: boolean; // false: a guest added by name, who can join later with an invitation
};

export type Group = {
  id: string;
  name: string;
  currency: string;
  members: Member[];
  myMemberId: string | null; // which member the logged-in user is in this group
};

export type Invitation = {
  code: string;
  guestMemberId: string | null;
  guestName: string | null;
  invitedByName: string | null;
  expiresAt: string;
};

export type InvitationPreview = {
  code: string;
  groupId: string;
  groupName: string;
  currency: string;
  memberCount: number;
  guestName: string | null;
  invitedByName: string | null;
  status: "PENDING" | "EXPIRED" | "ACCEPTED" | "REVOKED";
};

export async function fetchGroups(): Promise<Group[]> {
  return readResponse<Group[]>(await fetch("/api/groups", { cache: "no-store" }));
}

export async function fetchGroup(groupId: string): Promise<Group> {
  return readResponse<Group>(await fetch(`/api/groups/${groupId}`, { cache: "no-store" }));
}

export async function createGroup(name: string, currency: string): Promise<Group> {
  return readResponse<Group>(await fetch("/api/groups", jsonRequest("POST", { name, currency })));
}

// ----- Members -----

export async function addMember(groupId: string, displayName: string): Promise<Member> {
  return readResponse<Member>(await fetch(`/api/groups/${groupId}/members`, jsonRequest("POST", { displayName })));
}

export async function renameMember(groupId: string, memberId: string, displayName: string): Promise<Member> {
  return readResponse<Member>(
    await fetch(`/api/groups/${groupId}/members/${memberId}`, jsonRequest("PUT", { displayName })),
  );
}

export async function changeMemberRole(groupId: string, memberId: string, role: Member["role"]): Promise<Member> {
  return readResponse<Member>(
    await fetch(`/api/groups/${groupId}/members/${memberId}/role`, jsonRequest("PUT", { role })),
  );
}

export async function removeMember(groupId: string, memberId: string): Promise<void> {
  await readResponse<void>(await fetch(`/api/groups/${groupId}/members/${memberId}`, { method: "DELETE" }));
}

// ----- Invitations -----

export async function fetchInvitations(groupId: string): Promise<Invitation[]> {
  return readResponse<Invitation[]>(await fetch(`/api/groups/${groupId}/invitations`, { cache: "no-store" }));
}

// memberId: invite a guest to take over their place; null: invite a new person.
export async function createInvitation(groupId: string, memberId: string | null): Promise<Invitation> {
  return readResponse<Invitation>(await fetch(`/api/groups/${groupId}/invitations`, jsonRequest("POST", { memberId })));
}

export async function revokeInvitation(groupId: string, code: string): Promise<void> {
  await readResponse<void>(await fetch(`/api/groups/${groupId}/invitations/${code}`, { method: "DELETE" }));
}

export async function fetchInvitationPreview(code: string): Promise<InvitationPreview> {
  return readResponse<InvitationPreview>(await fetch(`/api/invitations/${code}`, { cache: "no-store" }));
}

export async function acceptInvitation(code: string): Promise<Group> {
  return readResponse<Group>(await fetch(`/api/invitations/${code}/accept`, { method: "POST" }));
}

export function invitationLink(code: string): string {
  return `${window.location.origin}/invite/${code}`;
}
