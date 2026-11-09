"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { Group, createGroup, fetchGroups } from "@/lib/groups";

export default function GroupsPage() {
  const [groups, setGroups] = useState<Group[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [name, setName] = useState("");
  const [currency, setCurrency] = useState("EUR");
  const [creatorName, setCreatorName] = useState("");
  const [submitting, setSubmitting] = useState(false);

  // Load the list of groups once, when the page opens.
  useEffect(() => {
    fetchGroups()
      .then(setGroups)
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const group = await createGroup(name, currency, creatorName);
      setGroups((current) => [...current, group]);
      setName("");
      setCreatorName("");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="mx-auto w-full max-w-2xl p-8">
      <h1 className="mb-6 text-3xl font-bold">My groups</h1>

      <section className="mb-8 rounded-lg border border-gray-300 p-5">
        <h2 className="mb-4 text-xl font-semibold">Create a group</h2>
        <form onSubmit={handleCreate} className="flex flex-col gap-3">
          <input
            className="rounded border border-gray-300 px-3 py-2"
            placeholder="Group name (e.g. Trip to Rome)"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
          <input
            className="rounded border border-gray-300 px-3 py-2"
            placeholder="Your name"
            value={creatorName}
            onChange={(e) => setCreatorName(e.target.value)}
            required
          />
          <select
            className="rounded border border-gray-300 px-3 py-2"
            value={currency}
            onChange={(e) => setCurrency(e.target.value)}
          >
            <option value="EUR">EUR</option>
            <option value="USD">USD</option>
            <option value="GBP">GBP</option>
            <option value="CHF">CHF</option>
          </select>
          <button
            type="submit"
            disabled={submitting}
            className="rounded bg-emerald-700 px-4 py-2 font-semibold text-white hover:bg-emerald-800 disabled:opacity-50"
          >
            {submitting ? "Creating..." : "Create group"}
          </button>
        </form>
      </section>

      {error && <p className="mb-4 rounded bg-red-100 p-3 text-red-800">{error}</p>}

      <section>
        <h2 className="mb-4 text-xl font-semibold">All groups</h2>
        {loading && <p>Loading...</p>}
        {!loading && groups.length === 0 && <p className="text-gray-500">No group yet. Create the first one above.</p>}
        <ul className="flex flex-col gap-3">
          {groups.map((group) => (
            <li key={group.id}>
              <Link
                href={`/groups/${group.id}`}
                className="flex items-center justify-between rounded-lg border border-gray-300 p-4 hover:bg-gray-50"
              >
                <span className="font-semibold">{group.name}</span>
                <span className="text-sm text-gray-500">
                  {group.members.length} member{group.members.length > 1 ? "s" : ""} · {group.currency}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      </section>
    </main>
  );
}
