
"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { fetchGroups, type Group } from "@/lib/groups";

export default function ExpensesPage() {
  const [groups, setGroups] = useState<Group[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    fetchGroups()
      .then(setGroups)
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <main className="mx-auto max-w-5xl px-6 py-10">
      <h1 className="sw-display text-4xl font-extrabold">
        Expenses
      </h1>

      <p className="mt-2 text-(--sw-muted)">
        Select a group to view and manage its shared expenses.
      </p>

      {loading && (
        <p className="mt-8">Loading groups...</p>
      )}

      {error && (
        <p role="alert" className="mt-8 text-(--sw-danger)">
          {error}
        </p>
      )}

      {!loading && !error && groups.length === 0 && (
        <p className="mt-8 rounded-xl border bg-white p-6">
          No groups available. Create a group first.
        </p>
      )}

      <div className="mt-8 grid gap-4 sm:grid-cols-2">
        {groups.map((group) => (
          <Link
            key={group.id}
            href={`/groups/${encodeURIComponent(group.id)}/expenses`}
            className="rounded-2xl border border-(--sw-line) bg-white p-6 transition hover:shadow-md"
          >
            <h2 className="sw-display text-xl font-bold">
              {group.name}
            </h2>

            <p className="mt-2 text-sm text-(--sw-muted)">
              {group.members.length} members
            </p>

            <div className="mt-4 flex items-center justify-between">
              <span className="rounded-full bg-(--sw-mint) px-3 py-1 text-sm font-semibold">
                {group.currency}
              </span>

              <span className="font-semibold text-(--sw-forest)">
                View expenses →
              </span>
            </div>
          </Link>
        ))}
      </div>
    </main>
  );
}
