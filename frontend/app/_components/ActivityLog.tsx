"use client";

import { useEffect, useState } from "react";
import { fetchActivity, type ActivityItem } from "@/lib/activity";
import { formatMoney } from "@/lib/currency";
import type { Group } from "@/lib/groups";

const REFRESH_MS = 15000;

const text = (value: unknown): string => (typeof value === "string" ? value : "");
const num = (value: unknown): number => (typeof value === "number" ? value : Number(value) || 0);

// Group activity, fed by the notification module of the backend (it listens to the events of the other modules).
export default function ActivityLog({ groupId, group }: { groupId: string; group?: Group }) {
  const [loaded, setLoaded] = useState<{ groupId: string; items: ActivityItem[] } | null>(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let cancelled = false;
    fetchActivity(groupId)
      .then((items) => {
        if (!cancelled) {
          setLoaded({ groupId, items });
          setError("");
        }
      })
      .catch((cause: Error) => {
        if (!cancelled) setError(cause.message);
      });
    return () => {
      cancelled = true;
    };
  }, [groupId, tick]);

  useEffect(() => {
    const id = window.setInterval(() => setTick((value) => value + 1), REFRESH_MS);
    return () => window.clearInterval(id);
  }, []);

  const currency = group?.currency || "EUR";
  const name = (memberId: unknown) =>
    group?.members.find((member) => member.id === memberId)?.displayName || "A member";

  function describe(item: ActivityItem): string {
    const d = item.details;
    const money = (value: unknown, code?: unknown) => formatMoney(num(value), text(code) || currency);

    switch (item.event) {
      case "group.created":
        return `Group "${text(d.name)}" was created (${text(d.currency)}).`;
      case "member.joined":
        return `${text(d.displayName) || "Someone"} joined the group.`;
      case "member.left":
        return `${name(d.memberId)} left the group.`;
      case "member.renamed":
        return `A member is now called ${text(d.displayName)}.`;
      case "expense.recorded":
        return `An expense of ${money(d.amount, d.currency)} was added.`;
      case "expense.corrected":
        return `An expense of ${money(d.amount, d.currency)} was corrected.`;
      case "expense.deleted":
        return "An expense was deleted.";
      case "settlement.declared":
        return `${name(d.debtorId)} declared a repayment of ${money(d.amount)} to ${name(d.creditorId)}.`;
      case "settlement.confirmed":
        return `The repayment of ${money(d.amount)} from ${name(d.debtorId)} to ${name(d.creditorId)} is confirmed.`;
      case "settlement.rejected":
        return "A repayment was rejected.";
      default:
        return item.event;
    }
  }

  const items = loaded?.groupId === groupId ? loaded.items : null;

  return (
    <section className="sw-panel p-6" aria-labelledby="activity-title">
      <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
        <h2 id="activity-title" className="text-xl font-bold">
          Group activity
        </h2>
        <button
          type="button"
          onClick={() => setTick((value) => value + 1)}
          className="rounded-lg px-3 py-1 text-sm font-semibold hover:bg-(--sw-mint)"
        >
          Refresh
        </button>
      </div>

      {error ? (
        <p className="text-red-700">{error}</p>
      ) : items === null ? (
        <p className="text-(--sw-muted)">Loading activity...</p>
      ) : items.length === 0 ? (
        <p className="text-(--sw-muted)">No activity recorded since the server started.</p>
      ) : (
        <ul className="space-y-2">
          {items.map((item, index) => (
            <li key={`${item.timestamp}-${index}`} className="rounded-xl border p-3">
              <p>{describe(item)}</p>
              <p className="text-xs text-(--sw-muted) mt-1">
                {new Date(item.timestamp).toLocaleString("en-GB")}
              </p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
