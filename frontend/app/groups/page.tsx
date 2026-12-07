
"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { Group, createGroup, fetchGroups } from "@/lib/groups";
import { CurrencyInfo, fetchSupportedCurrencies } from "@/lib/currency";
import { AvatarStack } from "./_components/Avatar";

// Used until the list of the currency module is loaded (or if it cannot be loaded).
const DEFAULT_CURRENCIES: CurrencyInfo[] = [{ code: "EUR", name: "Euro" }];

export default function GroupsPage() {
  const [groups, setGroups] = useState<Group[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [name, setName] = useState("");
  const [currency, setCurrency] = useState("EUR");
  const [currencies, setCurrencies] = useState<CurrencyInfo[]>(DEFAULT_CURRENCIES);
  const [currencyError, setCurrencyError] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [lastCreatedId, setLastCreatedId] = useState<string | null>(null);

  useEffect(() => {
    fetchGroups()
      .then(setGroups)
      .catch((e: Error) => setLoadError(e.message))
      .finally(() => setLoading(false));

    // The currencies a group can use are the ones the currency module can convert.
    fetchSupportedCurrencies()
      .then(setCurrencies)
      .catch(() => setCurrencyError(true));
  }, []);

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setFormError(null);

    try {
      const group = await createGroup(name, currency);
      setGroups((current) => [group, ...current]);
      setLastCreatedId(group.id);
      setName("");
    } catch (e) {
      setFormError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="mx-auto grid max-w-5xl gap-10 px-6 py-10 lg:grid-cols-[1fr_340px]">
      {/* Group list */}
      <section aria-labelledby="groups-title">
        <h1 id="groups-title" className="sw-display text-4xl font-extrabold">
          Your groups
        </h1>
        <p className="mt-2 max-w-prose text-(--sw-muted)">
          Create a group for any shared budget: a flat, a trip, or a dinner with friends.
        </p>

        <div className="mt-8 overflow-hidden rounded-2xl border border-(--sw-line) bg-white">
          {loading && <ListSkeleton />}

          {loadError && (
            <p role="alert" className="p-6 text-(--sw-danger)">
              Groups could not be loaded: {loadError}. Check that the backend is running, then reload the page.
            </p>
          )}

          {!loading && !loadError && groups.length === 0 && (
            <div className="px-6 py-14 text-center">
              <p className="sw-display text-xl font-bold">No groups yet</p>
              <p className="mt-1 text-(--sw-muted)">
                Create your first group using the form on this page, or open an invitation link that a friend sent you.
              </p>
            </div>
          )}

          <ul className="divide-y divide-(--sw-line)">
            {groups.map((group) => (
              <li
                key={group.id}
                className={group.id === lastCreatedId ? "sw-arrive" : undefined}
              >
                <Link
                  href={`/groups/${group.id}`}
                  className="flex items-center gap-4 px-5 py-4 hover:bg-(--sw-canvas) focus-visible:bg-(--sw-mint) focus-visible:outline-none"
                >
                  <AvatarStack names={group.members.map((m) => m.displayName)} />
                  <span className="min-w-0 flex-1">
                    <span className="block truncate font-semibold">{group.name}</span>
                    <span className="block text-sm text-(--sw-muted)">
                      {group.members.length}{" "}
                      {group.members.length === 1 ? "member" : "members"}
                    </span>
                  </span>
                  <span className="rounded-full bg-(--sw-mint) px-2.5 py-0.5 text-xs font-semibold text-(--sw-forest)">
                    {group.currency}
                  </span>
                  <Chevron />
                </Link>
              </li>
            ))}
          </ul>
        </div>
      </section>

      {/* Create form */}
      <aside className="lg:sticky lg:top-24 lg:self-start">
        <form
          onSubmit={handleCreate}
          className="rounded-2xl bg-(--sw-forest) p-6 text-white"
        >
          <h2 className="sw-display text-2xl font-bold">New group</h2>

          <label className="mt-5 block text-sm font-medium" htmlFor="group-name">
            Group name
          </label>
          <input
            id="group-name"
            className="mt-1.5 w-full rounded-lg border-0 bg-white px-3 py-2.5 text-(--sw-ink) placeholder:text-(--sw-muted) focus:outline-3 focus:outline-(--sw-sun)"
            placeholder="Trip to Rome"
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={50}
            required
          />

          <label className="mt-4 block text-sm font-medium" htmlFor="group-currency">
            Currency
          </label>
          <select
            id="group-currency"
            className="mt-1.5 w-full rounded-lg border-0 bg-white px-3 py-2.5 text-(--sw-ink) focus:outline-3 focus:outline-(--sw-sun)"
            value={currency}
            onChange={(e) => setCurrency(e.target.value)}
          >
            {currencies.map((c) => (
              <option key={c.code} value={c.code}>
                {c.code} · {c.name}
              </option>
            ))}
          </select>
          <p className="mt-1.5 text-xs text-white/70">
            {currencyError
              ? "The list of currencies could not be loaded: only EUR is available for now."
              : "Balances and settlements use this currency. An expense in another currency is converted for you."}
          </p>

          {formError && (
            <p
              role="alert"
              className="mt-4 rounded-lg bg-(--sw-danger-soft) px-3 py-2 text-sm text-(--sw-danger)"
            >
              {formError}
            </p>
          )}

          <button
            type="submit"
            disabled={submitting}
            className="mt-6 w-full rounded-lg bg-(--sw-sun) py-2.5 font-bold text-(--sw-ink) hover:brightness-95 focus-visible:outline-3 focus-visible:outline-white disabled:opacity-60"
          >
            {submitting ? "Creating group..." : "Create group"}
          </button>
          <p className="mt-3 text-xs text-white/70">
            You will be the administrator of this group.
          </p>
        </form>
      </aside>
    </main>
  );
}

function ListSkeleton() {
  return (
    <div className="divide-y divide-(--sw-line)" aria-label="Loading groups">
      {[0, 1, 2].map((i) => (
        <div key={i} className="flex items-center gap-4 px-5 py-4">
          <span className="h-8 w-16 rounded-full bg-(--sw-mint) motion-safe:animate-pulse" />
          <span className="h-4 flex-1 rounded bg-(--sw-mint) motion-safe:animate-pulse" />
        </div>
      ))}
    </div>
  );
}

function Chevron() {
  return (
    <svg
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
      className="text-(--sw-muted)"
    >
      <path
        d="M6 3l5 5-5 5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
