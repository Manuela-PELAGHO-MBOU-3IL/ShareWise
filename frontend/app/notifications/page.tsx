
"use client";

import { useEffect, useMemo, useState } from "react";
import { fetchGroups, type Group } from "@/lib/groups";
import { readResponse } from "@/lib/http";
import ActivityLog from "@/app/_components/ActivityLog";

type NotificationItem = {
  id: string;
  type:
    | "CASH_DECLARED"
    | "CASH_CONFIRMED"
    | "CASH_REJECTED"
    | "CARD_PAID"
    | "EXPENSE_ADDED"
    | "EXPENSE_UPDATED";
  otherId: string | null;
  amount: number;
  createdAt: string;
  read: boolean;
};

async function api<T>(
  url: string,
  options?: RequestInit,
): Promise<T> {
  const response = await fetch(url, {
    ...options,
    cache: "no-store",
    headers: {
      "Content-Type": "application/json",
      ...options?.headers,
    },
  });

  return readResponse<T>(response);
}

export default function NotificationsPage() {
  const [groups, setGroups] = useState<Group[]>([]);
  const [groupId, setGroupId] = useState("");
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loadedGroupId, setLoadedGroupId] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [showAll, setShowAll] = useState(false);

  const loading = Boolean(groupId) && loadedGroupId !== groupId;

  const selectedGroup = useMemo(
    () => groups.find((group) => group.id === groupId),
    [groups, groupId],
  );

  const unreadCount = notifications.filter(
    (notification) => !notification.read,
  ).length;

  const money = (amount: number) =>
    new Intl.NumberFormat("en-GB", {
      style: "currency",
      currency: selectedGroup?.currency || "EUR",
    }).format(amount);

  const memberName = (memberId: string) =>
    selectedGroup?.members.find(
      (member) => member.id === memberId,
    )?.displayName || "Someone";

  // Load the user's groups.
  useEffect(() => {
    let cancelled = false;

    fetchGroups()
      .then((data) => {
        if (cancelled) return;

        setGroups(data);

        if (data.length === 1) {
          setGroupId(data[0].id);
        }
      })
      .catch((cause: Error) => {
        if (!cancelled) {
          setError(cause.message);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  // Load notifications when the selected group changes.
  useEffect(() => {
    if (!groupId) return;

    let cancelled = false;

    const loadNotifications = async () => {
      try {
        const data = await api<NotificationItem[]>(
          `/api/groups/${encodeURIComponent(groupId)}/notifications`,
        );

        if (!cancelled) {
          setNotifications(data);
          setError("");
        }
      } catch (cause) {
        if (!cancelled) {
          setError(
            cause instanceof Error
              ? cause.message
              : "Notifications could not be loaded.",
          );
        }
      } finally {
        if (!cancelled) {
          setLoadedGroupId(groupId);
        }
      }
    };

    void loadNotifications();

    return () => {
      cancelled = true;
    };
  }, [groupId]);

  function notificationText(notification: NotificationItem) {
    const who = notification.otherId
      ? memberName(notification.otherId)
      : "Someone";

    const signed = `${notification.amount >= 0 ? "+" : "-"}${money(
      Math.abs(notification.amount),
    )}`;

    switch (notification.type) {
      case "CASH_DECLARED":
        return `${who} says they paid you ${money(notification.amount)} in cash. Confirm it once you have the money.`;

      case "CASH_CONFIRMED":
        return `${who} confirmed that they received your ${money(notification.amount)} cash payment.`;

      case "CASH_REJECTED":
        return `${who} says they did not receive your ${money(notification.amount)} cash payment. The debt stays open.`;

      case "CARD_PAID":
        return `${who} paid you ${money(notification.amount)} by bank card.`;

      case "EXPENSE_ADDED":
        return `A new expense was added. Your balance changes by ${signed}.`;

      case "EXPENSE_UPDATED":
        return `An expense was corrected. Your balance changes by ${signed}.`;
    }
  }

  async function markAllAsRead() {
    if (!groupId) return;

    try {
      await api<unknown>(
        `/api/groups/${encodeURIComponent(groupId)}/notifications/read-all`,
        { method: "POST" },
      );

      setNotifications((current) =>
        current.map((notification) => ({
          ...notification,
          read: true,
        })),
      );
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Notifications could not be updated.",
      );
    }
  }

  return (
    <main className="sw-dashboard">
      <section className="sw-dashboard-heading">
        <h1>Notifications</h1>
        <p className="text-(--sw-muted) mt-1">
          Stay up to date with expenses and repayments in your groups.
        </p>
      </section>

      <section className="sw-panel p-6">
        <h3 className="font-semibold mb-3">Select a group</h3>

        {groups.length > 0 ? (
          <select
            className="w-full border rounded-lg px-4 py-3 bg-white"
            value={groupId}
            onChange={(event) => {
              setGroupId(event.target.value);
              setShowAll(false);
              setError("");
            }}
          >
            <option value="">Choose a group</option>

            {groups.map((group) => (
              <option key={group.id} value={group.id}>
                {group.name} · {group.currency}
              </option>
            ))}
          </select>
        ) : (
          <p className="text-(--sw-muted)">
            You have no groups yet. Create one in Groups.
          </p>
        )}
      </section>

      {error && (
        <div className="bg-red-50 text-red-700 border border-red-200 p-4 rounded-lg">
          {error}
        </div>
      )}

      <section
        className="sw-panel p-6"
        aria-labelledby="notifications-title"
      >
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
          <h2
            id="notifications-title"
            className="text-xl font-bold"
          >
            Your notifications

            {unreadCount > 0 && (
              <span className="ml-2 rounded-full bg-(--sw-sun) px-2 py-0.5 text-xs font-bold">
                {unreadCount} new
              </span>
            )}
          </h2>

          {unreadCount > 0 && (
            <button
              type="button"
              onClick={() => void markAllAsRead()}
              className="rounded-lg px-3 py-1 text-sm font-semibold hover:bg-(--sw-mint)"
            >
              Mark all as read
            </button>
          )}
        </div>

        {!groupId ? (
          <p className="text-(--sw-muted)">
            Select a group to view its notifications.
          </p>
        ) : loading ? (
          <p className="text-(--sw-muted)">
            Loading notifications...
          </p>
        ) : notifications.length === 0 ? (
          <p className="text-(--sw-muted)">
            Nothing yet. You will be notified when an expense or repayment concerns you.
          </p>
        ) : (
          <>
            <ul className="space-y-2">
              {(showAll
                ? notifications
                : notifications.slice(0, 5)
              ).map((notification) => (
                <li
                  key={notification.id}
                  className={`rounded-xl border p-3 ${
                    notification.read
                      ? ""
                      : "border-(--sw-sun) bg-(--sw-sun-soft)"
                  }`}
                >
                  <p
                    className={
                      notification.read ? "" : "font-semibold"
                    }
                  >
                    {notificationText(notification)}
                  </p>

                  <p className="text-xs text-(--sw-muted) mt-1">
                    {new Date(
                      notification.createdAt,
                    ).toLocaleString("en-GB")}
                  </p>
                </li>
              ))}
            </ul>

            {notifications.length > 5 && (
              <button
                type="button"
                onClick={() => setShowAll((value) => !value)}
                className="mt-3 text-sm font-semibold underline"
              >
                {showAll
                  ? "Show fewer"
                  : `Show all (${notifications.length})`}
              </button>
            )}
          </>
        )}
      </section>

      {groupId && <ActivityLog groupId={groupId} group={selectedGroup} />}
    </main>
  );
}
