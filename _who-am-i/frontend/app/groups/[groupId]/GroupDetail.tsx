"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { ApiError, Group, Member, addMember, changeMemberRole, fetchGroup, removeMember } from "@/lib/groups";
import { forgetMe, rememberMe, useMyMemberId } from "@/lib/identity";
import { Avatar, AvatarStack } from "../_components/Avatar";

export default function GroupDetail() {
  const { groupId } = useParams<{ groupId: string }>();

  const [group, setGroup] = useState<Group | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [notFound, setNotFound] = useState(false);

  const [displayName, setDisplayName] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [lastAddedId, setLastAddedId] = useState<string | null>(null);

  const [busyMemberId, setBusyMemberId] = useState<string | null>(null);
  const [confirmRemoveId, setConfirmRemoveId] = useState<string | null>(null);
  const [memberError, setMemberError] = useState<string | null>(null);

  // Who is using the page: decides which actions are offered (the backend checks them again).
  const myMemberId = useMyMemberId(groupId);
  const me = group?.members.find((m) => m.id === myMemberId) ?? null;
  const iAmAdministrator = me?.role === "ADMIN";

  useEffect(() => {
    fetchGroup(groupId)
      .then(setGroup)
      .catch((e: Error) => {
        if (e instanceof ApiError && e.status === 404) {
          setNotFound(true);
        } else {
          setLoadError(e.message);
        }
      });
  }, [groupId]);

  async function handleAddMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!group || !me) return;
    setSubmitting(true);
    setFormError(null);
    try {
      const member = await addMember(group.id, me.id, displayName);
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
    if (!group || !me) return;
    setBusyMemberId(member.id);
    setMemberError(null);
    try {
      const updated = await changeMemberRole(group.id, me.id, member.id, member.role === "ADMIN" ? "MEMBER" : "ADMIN");
      setGroup({ ...group, members: group.members.map((m) => (m.id === updated.id ? updated : m)) });
    } catch (e) {
      setMemberError((e as Error).message);
    } finally {
      setBusyMemberId(null);
    }
  }

  async function handleRemove(member: Member) {
    if (!group || !me) return;
    setBusyMemberId(member.id);
    setMemberError(null);
    try {
      await removeMember(group.id, me.id, member.id);
      setGroup({ ...group, members: group.members.filter((m) => m.id !== member.id) });
      if (member.id === me.id) forgetMe(group.id);
    } catch (e) {
      setMemberError((e as Error).message);
    } finally {
      setBusyMemberId(null);
      setConfirmRemoveId(null);
    }
  }

  const adminCount = group ? group.members.filter((m) => m.role === "ADMIN").length : 0;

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

      {!group && !loadError && !notFound && <p className="mt-10 text-(--sw-muted)">Loading group...</p>}

      {notFound && (
        <div className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-14 text-center">
          <p className="sw-display text-2xl font-bold">Group not found</p>
          <p className="mx-auto mt-2 max-w-md text-(--sw-muted)">
            This group does not exist or has been deleted. Go back to your groups to open another one or create a new group.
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

          {me ? (
            <div className="mt-6 flex flex-wrap items-center gap-3 rounded-xl bg-(--sw-mint) px-4 py-3 text-sm">
              <Avatar name={me.displayName} index={group.members.indexOf(me)} size="sm" />
              <span>
                You are <strong>{me.displayName}</strong> · {iAmAdministrator ? "Administrator" : "Member"}
              </span>
              <span className="flex-1" />
              <button
                type="button"
                onClick={() => forgetMe(group.id)}
                className="rounded-md px-2 py-1 font-semibold text-(--sw-forest) hover:underline focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
              >
                Not you? Switch
              </button>
            </div>
          ) : (
            <section aria-labelledby="who-title" className="mt-6 rounded-2xl border-2 border-(--sw-sun) bg-(--sw-sun-soft) p-6">
              <h2 id="who-title" className="sw-display text-xl font-bold">
                Who are you in this group?
              </h2>
              <p className="mt-1 text-sm text-(--sw-muted)">
                Pick your name. ShareWise remembers it on this browser, and your role decides what you can do.
              </p>
              <ul className="mt-4 flex flex-wrap gap-2">
                {group.members.map((member, index) => (
                  <li key={member.id}>
                    <button
                      type="button"
                      onClick={() => rememberMe(group.id, member.id)}
                      className="flex items-center gap-2 rounded-full border border-(--sw-line) bg-white py-1 pl-1 pr-4 font-semibold hover:border-(--sw-forest) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
                    >
                      <Avatar name={member.displayName} index={index} size="sm" />
                      {member.displayName}
                    </button>
                  </li>
                ))}
              </ul>
            </section>
          )}

          <div className="mt-8 grid gap-10 lg:grid-cols-[1fr_340px]">
            <section aria-labelledby="members-title">
              <h2 id="members-title" className="sw-display text-2xl font-bold">
                Members
              </h2>
              <ul className="mt-4 divide-y divide-(--sw-line) overflow-hidden rounded-2xl border border-(--sw-line) bg-white">
                {group.members.map((member, index) => {
                  const isLastAdministrator = member.role === "ADMIN" && adminCount === 1;
                  const busy = busyMemberId === member.id;
                  const isMe = member.id === me?.id;
                  // Administrators manage roles and members; everyone can leave.
                  const canChangeRole = iAmAdministrator;
                  const canRemove = isMe || iAmAdministrator;
                  return (
                    <li
                      key={member.id}
                      className={`flex flex-wrap items-center gap-x-4 gap-y-2 px-5 py-3.5 ${member.id === lastAddedId ? "sw-arrive" : ""}`}
                    >
                      <Avatar name={member.displayName} index={index} />
                      <span className="flex flex-1 items-center gap-2 font-semibold">
                        {member.displayName}
                        {isMe && (
                          <span className="rounded-full bg-(--sw-mint) px-2 py-0.5 text-xs font-bold text-(--sw-forest)">You</span>
                        )}
                      </span>
                      {member.role === "ADMIN" && (
                        <span className="rounded-full bg-(--sw-sun-soft) px-2.5 py-0.5 text-xs font-bold text-[#7a5300]">Administrator</span>
                      )}

                      {confirmRemoveId === member.id ? (
                        <span className="flex items-center gap-2 text-sm">
                          <span className="text-(--sw-muted)">{isMe ? "Leave the group?" : `Remove ${member.displayName}?`}</span>
                          <button
                            type="button"
                            onClick={() => handleRemove(member)}
                            disabled={busy}
                            className="rounded-md bg-(--sw-danger) px-3 py-1 font-semibold text-white hover:brightness-110 focus-visible:outline-2 focus-visible:outline-(--sw-danger) disabled:opacity-60"
                          >
                            {busy ? (isMe ? "Leaving..." : "Removing...") : isMe ? "Leave" : "Remove"}
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmRemoveId(null)}
                            className="rounded-md px-3 py-1 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
                          >
                            Cancel
                          </button>
                        </span>
                      ) : (
                        <span className="flex items-center gap-1 text-sm">
                          {canChangeRole && (
                            <button
                              type="button"
                              onClick={() => handleToggleAdministrator(member)}
                              disabled={busy || isLastAdministrator}
                              title={isLastAdministrator ? "Make another member admin first" : undefined}
                              className="rounded-md px-3 py-1 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest) disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent"
                            >
                              {member.role === "ADMIN" ? "Remove admin" : "Make admin"}
                            </button>
                          )}
                          {canRemove && (
                            <button
                              type="button"
                              onClick={() => {
                                setMemberError(null);
                                setConfirmRemoveId(member.id);
                              }}
                              disabled={busy || isLastAdministrator}
                              title={isLastAdministrator ? "Make another member admin first" : undefined}
                              className="rounded-md px-3 py-1 font-semibold text-(--sw-danger) hover:bg-(--sw-danger-soft) focus-visible:outline-2 focus-visible:outline-(--sw-danger) disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:bg-transparent"
                            >
                              {isMe ? "Leave" : "Remove"}
                            </button>
                          )}
                        </span>
                      )}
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
                Any member can add people. Administrators manage roles and can remove members. Everyone can leave once
                their balance is settled, and a group always keeps at least one administrator.
              </p>
            </section>

            <aside className="lg:self-start">
              <form onSubmit={handleAddMember} className="rounded-2xl border border-(--sw-line) bg-white p-6">
                <h2 className="sw-display text-xl font-bold">Add a member</h2>
                <p className="mt-1 text-sm text-(--sw-muted)">
                  {me ? "They can take part in expenses right away." : "Choose who you are first, above."}
                </p>

                <label htmlFor="member-name" className="mt-5 block text-sm font-medium">
                  Name
                </label>
                <input
                  id="member-name"
                  className="mt-1.5 w-full rounded-lg border border-(--sw-line) px-3 py-2.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)"
                  placeholder="Ben"
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  maxLength={50}
                  required
                  disabled={!me}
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
                  disabled={submitting || !me}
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
