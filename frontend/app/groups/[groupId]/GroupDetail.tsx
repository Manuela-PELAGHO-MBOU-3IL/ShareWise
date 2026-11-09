"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { Group, addMember, fetchGroup } from "@/lib/groups";
import { Avatar, AvatarStack } from "../_components/Avatar";

export default function GroupDetail() {
  const { groupId } = useParams<{ groupId: string }>();

  const [group, setGroup] = useState<Group | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [displayName, setDisplayName] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [lastAddedId, setLastAddedId] = useState<string | null>(null);

  useEffect(() => {
    fetchGroup(groupId)
      .then(setGroup)
      .catch((e: Error) => setLoadError(e.message));
  }, [groupId]);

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

      {!group && !loadError && <p className="mt-10 text-(--sw-muted)">Loading group...</p>}

      {loadError && (
        <div role="alert" className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-12 text-center">
          <p className="sw-display text-xl font-bold">This group could not be opened</p>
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
          </header>

          <div className="mt-8 grid gap-10 lg:grid-cols-[1fr_340px]">
            <section aria-labelledby="members-title">
              <h2 id="members-title" className="sw-display text-2xl font-bold">
                Members
              </h2>
              <ul className="mt-4 divide-y divide-(--sw-line) overflow-hidden rounded-2xl border border-(--sw-line) bg-white">
                {group.members.map((member, index) => (
                  <li
                    key={member.id}
                    className={`flex items-center gap-4 px-5 py-3.5 ${member.id === lastAddedId ? "sw-arrive" : ""}`}
                  >
                    <Avatar name={member.displayName} index={index} />
                    <span className="flex-1 font-semibold">{member.displayName}</span>
                    {member.role === "ADMIN" && (
                      <span className="rounded-full bg-(--sw-sun-soft) px-2.5 py-0.5 text-xs font-bold text-[#7a5300]">Admin</span>
                    )}
                  </li>
                ))}
              </ul>
            </section>

            <aside className="lg:self-start">
              <form onSubmit={handleAddMember} className="rounded-2xl border border-(--sw-line) bg-white p-6">
                <h2 className="sw-display text-xl font-bold">Add a member</h2>
                <p className="mt-1 text-sm text-(--sw-muted)">They can take part in expenses right away.</p>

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
