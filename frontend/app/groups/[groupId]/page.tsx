"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { Group, addMember, fetchGroup } from "@/lib/groups";

export default function GroupDetailPage() {
  const { groupId } = useParams<{ groupId: string }>();

  const [group, setGroup] = useState<Group | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [displayName, setDisplayName] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    fetchGroup(groupId)
      .then(setGroup)
      .catch((e: Error) => setError(e.message));
  }, [groupId]);

  async function handleAddMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!group) return;
    setSubmitting(true);
    setError(null);
    try {
      const member = await addMember(group.id, displayName);
      setGroup({ ...group, members: [...group.members, member] });
      setDisplayName("");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="mx-auto w-full max-w-2xl p-8">
      <Link href="/groups" className="text-sm text-emerald-700 hover:underline">
        ← Back to my groups
      </Link>

      {!group && !error && <p className="mt-6">Loading...</p>}

      {group && (
        <>
          <h1 className="mt-4 text-3xl font-bold">{group.name}</h1>
          <p className="mb-6 text-gray-500">Currency: {group.currency}</p>

          <section className="mb-8">
            <h2 className="mb-3 text-xl font-semibold">Members</h2>
            <ul className="flex flex-col gap-2">
              {group.members.map((member) => (
                <li key={member.id} className="flex items-center justify-between rounded border border-gray-300 px-4 py-2">
                  <span>{member.displayName}</span>
                  {member.role === "ADMIN" && (
                    <span className="rounded bg-emerald-100 px-2 py-0.5 text-xs font-semibold text-emerald-800">ADMIN</span>
                  )}
                </li>
              ))}
            </ul>
          </section>

          <section className="rounded-lg border border-gray-300 p-5">
            <h2 className="mb-4 text-xl font-semibold">Add a member</h2>
            <form onSubmit={handleAddMember} className="flex gap-3">
              <input
                className="flex-1 rounded border border-gray-300 px-3 py-2"
                placeholder="Name (e.g. Ben)"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                required
              />
              <button
                type="submit"
                disabled={submitting}
                className="rounded bg-emerald-700 px-4 py-2 font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
              >
                {submitting ? "Adding..." : "Add"}
              </button>
            </form>
          </section>
        </>
      )}

      {error && <p className="mt-4 rounded bg-red-100 p-3 text-red-800">{error}</p>}
    </main>
  );
}
