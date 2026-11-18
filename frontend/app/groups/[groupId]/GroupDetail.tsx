"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import {
  ApiError,
  Group,
  Invitation,
  Member,
  addMember,
  changeMemberRole,
  createInvitation,
  fetchGroup,
  fetchInvitations,
  invitationLink,
  removeMember,
  renameMember,
  revokeInvitation,
} from "@/lib/groups";
import { Avatar, AvatarStack } from "../_components/Avatar";

const smallButton =
  "rounded-md px-2.5 py-1 font-semibold focus-visible:outline-2 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent";
const forestButton = `${smallButton} text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-(--sw-forest)`;
const dangerButton = `${smallButton} text-(--sw-danger) hover:bg-(--sw-danger-soft) focus-visible:outline-(--sw-danger)`;
const inputClass =
  "w-full rounded-lg border border-(--sw-line) px-3 py-2.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)";

function formatDate(iso: string) {
  return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short" }).format(new Date(iso));
}

export default function GroupDetail() {
  const { groupId } = useParams<{ groupId: string }>();
  const router = useRouter();

  const [group, setGroup] = useState<Group | null>(null);
  const [invitations, setInvitations] = useState<Invitation[]>([]);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [unavailable, setUnavailable] = useState<"missing" | "forbidden" | null>(null);

  const [displayName, setDisplayName] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [lastAddedId, setLastAddedId] = useState<string | null>(null);

  const [busyMemberId, setBusyMemberId] = useState<string | null>(null);
  const [confirmRemoveId, setConfirmRemoveId] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editName, setEditName] = useState("");
  const [memberError, setMemberError] = useState<string | null>(null);

  const [inviting, setInviting] = useState(false);
  const [inviteError, setInviteError] = useState<string | null>(null);
  const [newInviteCode, setNewInviteCode] = useState<string | null>(null);
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([fetchGroup(groupId), fetchInvitations(groupId)])
      .then(([loadedGroup, loadedInvitations]) => {
        setGroup(loadedGroup);
        setInvitations(loadedInvitations);
      })
      .catch((e: Error) => {
        if (e instanceof ApiError && e.status === 404) setUnavailable("missing");
        else if (e instanceof ApiError && e.status === 403) setUnavailable("forbidden");
        else setLoadError(e.message);
      });
  }, [groupId]);

  // The logged-in user's place in this group decides which actions are offered.
  // The backend checks every action again.
  const me = group?.members.find((m) => m.id === group.myMemberId) ?? null;
  const iAmAdministrator = me?.role === "ADMIN";
  const adminCount = group ? group.members.filter((m) => m.role === "ADMIN").length : 0;

  function replaceMember(updated: Member) {
    setGroup((current) =>
      current ? { ...current, members: current.members.map((m) => (m.id === updated.id ? updated : m)) } : current,
    );
  }

  async function handleAddMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!group) return;
    setSubmitting(true);
    setFormError(null);
    try {
      const member = await addMember(group.id, displayName);
      setGroup({ ...group, members: [...group.members, member] });
      setLastAddedId(member.id);
      setDisplayName("");
    } catch (e) {
      setFormError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  async function handleToggleAdministrator(member: Member) {
    if (!group) return;
    setBusyMemberId(member.id);
    setMemberError(null);
    try {
      replaceMember(await changeMemberRole(group.id, member.id, member.role === "ADMIN" ? "MEMBER" : "ADMIN"));
    } catch (e) {
      setMemberError((e as Error).message);
    } finally {
      setBusyMemberId(null);
    }
  }

  async function handleRename(event: FormEvent<HTMLFormElement>, member: Member) {
    event.preventDefault();
    if (!group) return;
    setBusyMemberId(member.id);
    setMemberError(null);
    try {
      replaceMember(await renameMember(group.id, member.id, editName));
      setEditingId(null);
    } catch (e) {
      setMemberError((e as Error).message);
    } finally {
      setBusyMemberId(null);
    }
  }

  async function handleRemove(member: Member) {
    if (!group) return;
    setBusyMemberId(member.id);
    setMemberError(null);
    try {
      await removeMember(group.id, member.id);
      if (member.id === me?.id) {
        router.push("/groups");
        return;
      }
      setGroup({ ...group, members: group.members.filter((m) => m.id !== member.id) });
      setInvitations((current) => current.filter((i) => i.guestMemberId !== member.id));
    } catch (e) {
      setMemberError((e as Error).message);
    } finally {
      setBusyMemberId(null);
      setConfirmRemoveId(null);
    }
  }

  // guestId: link for a guest to take over their place; null: link for anyone new.
  async function handleInvite(guestId: string | null) {
    if (!group) return;
    setInviting(true);
    setInviteError(null);
    try {
      const invitation = await createInvitation(group.id, guestId);
      setInvitations((current) => [
        invitation,
        ...current.filter((i) => !(guestId && i.guestMemberId === guestId)),
      ]);
      setNewInviteCode(invitation.code);
      copyLink(invitation.code);
    } catch (e) {
      setInviteError((e as Error).message);
    } finally {
      setInviting(false);
    }
  }

  async function handleRevoke(code: string) {
    if (!group) return;
    setInviteError(null);
    try {
      await revokeInvitation(group.id, code);
      setInvitations((current) => current.filter((i) => i.code !== code));
      if (newInviteCode === code) setNewInviteCode(null);
    } catch (e) {
      setInviteError((e as Error).message);
    }
  }

  function copyLink(code: string) {
    navigator.clipboard
      ?.writeText(invitationLink(code))
      .then(() => setCopiedCode(code))
      .catch(() => setCopiedCode(null));
  }

  return (
    <main className="mx-auto max-w-5xl px-6 py-10">
      <Link
        href="/groups"
        className="inline-flex items-center gap-1 rounded text-sm font-semibold text-(--sw-forest) hover:underline focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
      >
        <svg width="14" height="14" viewBox="0 0 16 16" aria-hidden="true">
          <path d="M10 3L5 8l5 5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
        All groups
      </Link>

      {!group && !loadError && !unavailable && <p className="mt-10 text-(--sw-muted)">Loading group...</p>}

      {unavailable && (
        <div className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-14 text-center">
          <p className="sw-display text-2xl font-bold">
            {unavailable === "missing" ? "Group not found" : "You are not a member of this group"}
          </p>
          <p className="mx-auto mt-2 max-w-md text-(--sw-muted)">
            {unavailable === "missing"
              ? "This group does not exist or has been deleted."
              : "Ask a member of the group to send you an invitation link."}
          </p>
          <Link
            href="/groups"
            className="mt-6 inline-block rounded-lg bg-(--sw-forest) px-5 py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
          >
            Back to groups
          </Link>
        </div>
      )}

      {loadError && (
        <div role="alert" className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-12 text-center">
          <p className="sw-display text-xl font-bold">Could not open this group</p>
          <p className="mt-1 text-(--sw-muted)">{loadError}</p>
        </div>
      )}

      {group && (
        <>
          <header className="mt-6 flex flex-wrap items-end justify-between gap-6 border-b border-(--sw-line) pb-8">
            <div>
              <AvatarStack names={group.members.map((m) => m.displayName)} size="md" max={6} />
              <h1 className="sw-display mt-4 text-5xl font-extrabold">{group.name}</h1>
              {me && (
                <p className="mt-2 text-sm text-(--sw-muted)">
                  You are <strong className="text-(--sw-ink)">{me.displayName}</strong> in this group ·{" "}
                  {iAmAdministrator ? "Administrator" : "Member"}
                </p>
              )}
            </div>
            <dl className="flex gap-8 text-sm">
              <div>
                <dt className="text-(--sw-muted)">Members</dt>
                <dd className="sw-display text-2xl font-bold">{group.members.length}</dd>
              </div>
              <div>
                <dt className="text-(--sw-muted)">Currency</dt>
                <dd className="sw-display text-2xl font-bold">{group.currency}</dd>
              </div>
            </dl>
            <Link
              href={`/groups/${group.id}/expenses`}
              className="rounded-lg bg-(--sw-forest) px-5 py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
            >
              Expenses
            </Link>
          </header>

          <div className="mt-8 grid gap-10 lg:grid-cols-[1fr_340px]">
            <section aria-labelledby="members-title" className="min-w-0">
              <h2 id="members-title" className="sw-display text-2xl font-bold">
                Members
              </h2>
              <ul className="mt-4 divide-y divide-(--sw-line) overflow-hidden rounded-2xl border border-(--sw-line) bg-white">
                {group.members.map((member, index) => {
                  const isLastAdministrator = member.role === "ADMIN" && adminCount === 1;
                  const busy = busyMemberId === member.id;
                  const isMe = member.id === me?.id;
                  // Administrators manage roles and members; everyone can rename or remove themselves.
                  const canManage = isMe || iAmAdministrator;
                  return (
                    <li
                      key={member.id}
                      className={`flex flex-wrap items-center gap-x-4 gap-y-2 px-5 py-3.5 ${member.id === lastAddedId ? "sw-arrive" : ""}`}
                    >
                      <Avatar name={member.displayName} index={index} />

                      {editingId === member.id ? (
                        <form onSubmit={(e) => handleRename(e, member)} className="flex flex-1 items-center gap-2">
                          <input
                            aria-label={`New name for ${member.displayName}`}
                            className="min-w-0 flex-1 rounded-lg border border-(--sw-line) px-3 py-1.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)"
                            value={editName}
                            onChange={(e) => setEditName(e.target.value)}
                            maxLength={50}
                            required
                            autoFocus
                          />
                          <button type="submit" disabled={busy} className={forestButton}>
                            Save
                          </button>
                          <button type="button" onClick={() => setEditingId(null)} className={forestButton}>
                            Cancel
                          </button>
                        </form>
                      ) : (
                        <span className="flex min-w-0 flex-1 flex-wrap items-center gap-2 font-semibold">
                          <span className="truncate">{member.displayName}</span>
                          {isMe && (
                            <span className="rounded-full bg-(--sw-mint) px-2 py-0.5 text-xs font-bold text-(--sw-forest)">You</span>
                          )}
                          {member.role === "ADMIN" && (
                            <span className="rounded-full bg-(--sw-sun-soft) px-2 py-0.5 text-xs font-bold text-[#7a5300]">
                              Administrator
                            </span>
                          )}
                          {!member.hasAccount && (
                            <span
                              title="Added by name. Send an invitation so this person can log in and see the group."
                              className="rounded-full border border-(--sw-line) px-2 py-0.5 text-xs font-semibold text-(--sw-muted)"
                            >
                              Guest
                            </span>
                          )}
                        </span>
                      )}

                      {editingId !== member.id &&
                        (confirmRemoveId === member.id ? (
                          <span className="flex items-center gap-2 text-sm">
                            <span className="text-(--sw-muted)">
                              {isMe ? "Leave the group?" : `Remove ${member.displayName}?`}
                            </span>
                            <button
                              type="button"
                              onClick={() => handleRemove(member)}
                              disabled={busy}
                              className="rounded-md bg-(--sw-danger) px-3 py-1 font-semibold text-white hover:brightness-110 focus-visible:outline-2 focus-visible:outline-(--sw-danger) disabled:opacity-60"
                            >
                              {busy ? "Please wait..." : isMe ? "Leave" : "Remove"}
                            </button>
                            <button type="button" onClick={() => setConfirmRemoveId(null)} className={forestButton}>
                              Cancel
                            </button>
                          </span>
                        ) : (
                          <span className="flex flex-wrap items-center gap-0.5 text-sm">
                            {!member.hasAccount && me && (
                              <button
                                type="button"
                                onClick={() => handleInvite(member.id)}
                                disabled={inviting}
                                className={forestButton}
                              >
                                Invite
                              </button>
                            )}
                            {canManage && (
                              <button
                                type="button"
                                onClick={() => {
                                  setMemberError(null);
                                  setEditName(member.displayName);
                                  setEditingId(member.id);
                                }}
                                className={forestButton}
                              >
                                Rename
                              </button>
                            )}
                            {iAmAdministrator && (
                              <button
                                type="button"
                                onClick={() => handleToggleAdministrator(member)}
                                disabled={busy || isLastAdministrator}
                                title={isLastAdministrator ? "Make another member admin first" : undefined}
                                className={forestButton}
                              >
                                {member.role === "ADMIN" ? "Remove admin" : "Make admin"}
                              </button>
                            )}
                            {canManage && (
                              <button
                                type="button"
                                onClick={() => {
                                  setMemberError(null);
                                  setConfirmRemoveId(member.id);
                                }}
                                disabled={busy || isLastAdministrator}
                                title={isLastAdministrator ? "Make another member admin first" : undefined}
                                className={dangerButton}
                              >
                                {isMe ? "Leave" : "Remove"}
                              </button>
                            )}
                          </span>
                        ))}
                    </li>
                  );
                })}
              </ul>
              {memberError && (
                <p role="alert" className="mt-3 rounded-lg bg-(--sw-danger-soft) px-4 py-2.5 text-sm text-(--sw-danger)">
                  {memberError}
                </p>
              )}
              <p className="mt-3 text-sm text-(--sw-muted)">
                Guests are people added by name: they can join later with an invitation link and keep their expenses.
                Administrators manage roles and members. Everyone can leave once their balance is settled.
              </p>
            </section>

            <aside className="space-y-6 lg:self-start">
              <section aria-labelledby="invite-title" className="rounded-2xl bg-(--sw-forest) p-6 text-white">
                <h2 id="invite-title" className="sw-display text-xl font-bold">
                  Invite people
                </h2>
                <p className="mt-1 text-sm text-white/75">
                  Send a link. Your friend creates an account (or logs in) and joins the group. Links work for 7 days.
                </p>
                <button
                  type="button"
                  onClick={() => handleInvite(null)}
                  disabled={inviting || !me}
                  className="mt-4 w-full rounded-lg bg-(--sw-sun) py-2.5 font-bold text-(--sw-ink) hover:brightness-95 focus-visible:outline-3 focus-visible:outline-white disabled:opacity-60"
                >
                  {inviting ? "Creating link..." : "Create an invitation link"}
                </button>

                {newInviteCode && (
                  <div className="mt-4">
                    <label htmlFor="invite-link" className="block text-xs font-semibold text-white/75">
                      {copiedCode === newInviteCode ? "Link copied. Paste it in a message:" : "Copy this link:"}
                    </label>
                    <input
                      id="invite-link"
                      readOnly
                      value={invitationLink(newInviteCode)}
                      onFocus={(e) => e.target.select()}
                      className="mt-1 w-full rounded-lg bg-white px-3 py-2 text-sm text-(--sw-ink)"
                    />
                  </div>
                )}

                {inviteError && (
                  <p role="alert" className="mt-3 rounded-lg bg-(--sw-danger-soft) px-3 py-2 text-sm text-(--sw-danger)">
                    {inviteError}
                  </p>
                )}

                {invitations.length > 0 && (
                  <ul className="mt-5 space-y-2 border-t border-white/20 pt-4">
                    {invitations.map((invitation) => (
                      <li key={invitation.code} className="flex items-center gap-2 text-sm">
                        <span className="min-w-0 flex-1">
                          <span className="block truncate font-semibold">
                            {invitation.guestName ? `For ${invitation.guestName}` : "Anyone with the link"}
                          </span>
                          <span className="block text-xs text-white/65">
                            Until {formatDate(invitation.expiresAt)}
                            {invitation.invitedByName ? ` · by ${invitation.invitedByName}` : ""}
                          </span>
                        </span>
                        <button
                          type="button"
                          onClick={() => copyLink(invitation.code)}
                          className="rounded-md px-2 py-1 font-semibold hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-white"
                        >
                          {copiedCode === invitation.code ? "Copied" : "Copy"}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleRevoke(invitation.code)}
                          className="rounded-md px-2 py-1 font-semibold text-white/75 hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-white"
                        >
                          Cancel
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              <form onSubmit={handleAddMember} className="rounded-2xl border border-(--sw-line) bg-white p-6">
                <h2 className="sw-display text-xl font-bold">Add someone without an account</h2>
                <p className="mt-1 text-sm text-(--sw-muted)">
                  They can take part in expenses right away, and join with an invitation later.
                </p>

                <label htmlFor="member-name" className="mt-5 block text-sm font-medium">
                  Name
                </label>
                <input
                  id="member-name"
                  className={`mt-1.5 ${inputClass}`}
                  placeholder="Ben"
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  maxLength={50}
                  required
                  aria-invalid={formError ? true : undefined}
                  aria-describedby={formError ? "member-error" : undefined}
                />

                {formError && (
                  <p id="member-error" role="alert" className="mt-2 text-sm text-(--sw-danger)">
                    {formError}
                  </p>
                )}

                <button
                  type="submit"
                  disabled={submitting}
                  className="mt-5 w-full rounded-lg bg-(--sw-forest) py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun) disabled:opacity-60"
                >
                  {submitting ? "Adding member..." : "Add member"}
                </button>
              </form>
            </aside>
          </div>
        </>
      )}
    </main>
  );
}
