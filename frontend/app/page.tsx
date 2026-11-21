"use client";

import { useEffect, useState } from "react";
import { fetchGroups, type Group } from "@/lib/groups";
import { readResponse } from "@/lib/http";
import CardPaymentForm, { type CardDetails } from "@/app/_components/CardPaymentForm";

type Transfer = {
  debtorId: string;
  creditorId: string;
  amount: number;
};

type HistoryItem = {
  settlement: Settlement;
  createdAt: string | null;
};

type PaymentMethod = "CASH" | "CARD";

type NotificationItem = {
  id: string;
  type: "CASH_DECLARED" | "CASH_CONFIRMED" | "CASH_REJECTED" | "CARD_PAID" | "EXPENSE_ADDED" | "EXPENSE_UPDATED";
  otherId: string | null;
  amount: number;
  createdAt: string;
  read: boolean;
};

type Settlement = {
  id: string;
  groupId: string;
  debtorId: string;
  creditorId: string;
  amount: number;
  status: string;
  method: "CASH" | "CARD";
};

async function api<T>(url: string, options?: RequestInit): Promise<T> {
  return readResponse<T>(
    await fetch(url, {
      ...options,
      cache: "no-store",
      headers: { "Content-Type": "application/json", ...options?.headers },
    }),
  );
}

export default function Home() {
  const [groupId, setGroupId] = useState("");
  const [availableGroups, setAvailableGroups] = useState<Group[]>([]);
  const [groupsLoadError, setGroupsLoadError] = useState("");
  const [balances, setBalances] = useState<Record<string, number>>({});
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [pending, setPending] = useState<Settlement[]>([]);
  const [history, setHistory] = useState<HistoryItem[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [showAllNotifications, setShowAllNotifications] = useState(false);
  // Payment method chosen by the user for each debt (nothing is chosen for them).
  const [methods, setMethods] = useState<Record<string, PaymentMethod | undefined>>({});

  const [loading, setLoading] = useState(false);
  const [busyKey, setBusyKey] = useState<string | null>(null);
  // Amount typed for each "you owe" line (empty = the whole remaining amount).
  const [amounts, setAmounts] = useState<Record<string, string>>({});
  // "Pay by card" form currently open (key = debtor-creditor, same as the amount fields).
  const [cardFor, setCardFor] = useState<string | null>(null);
  // Cash repayments for which the creditor ticked "I received the cash".
  const [received, setReceived] = useState<Record<string, boolean>>({});
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const selectedGroup = availableGroups.find((group) => group.id === groupId);
  const me = selectedGroup?.myMemberId ?? null;

  const money = (value: number) =>
    new Intl.NumberFormat("en-GB", {
      style: "currency",
      currency: selectedGroup?.currency || "EUR",
    }).format(value);

  // Display member names instead of ids, and "you" for the logged-in user.
  const memberName = (memberId: string) =>
    selectedGroup?.members.find((member) => member.id === memberId)?.displayName || "Former member";
  const nameOrYou = (memberId: string) => (memberId === me ? "You" : memberName(memberId));

  useEffect(() => {
    fetchGroups()
      .then((data) => {
        setAvailableGroups(data);
        setGroupsLoadError("");
        // Open the first group directly when there is only one.
        if (data.length === 1) {
          void loadGroup(data[0].id);
        }
      })
      .catch((e: Error) => setGroupsLoadError(e.message));
    // loadGroup only uses setters; running once on mount is intended.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // silent = background refresh: no loading state and no error banner if it fails.
  async function loadGroup(requestedGroupId = groupId, keepMessage = false, silent = false) {
    const id = requestedGroupId.trim();
    if (!id) {
      setError("Select a group first.");
      return;
    }

    setGroupId(id);
    if (!silent) {
      setLoading(true);
      setError("");
      setCardFor(null);
      if (!keepMessage) setMessage("");
    }

    try {
      const encoded = encodeURIComponent(id);
      const [balanceData, transferData, pendingData, historyData, notificationData] = await Promise.all([
        api<Record<string, number>>(`/api/groups/${encoded}/balances`),
        api<Transfer[]>(`/api/groups/${encoded}/transfers`),
        api<Settlement[]>(`/api/groups/${encoded}/settlements`),
        api<HistoryItem[]>(`/api/groups/${encoded}/settlements/history`),
        api<NotificationItem[]>(`/api/groups/${encoded}/notifications`),
      ]);
      setBalances(balanceData);
      setTransfers(transferData);
      setPending(pendingData);
      setHistory(historyData);
      setNotifications(notificationData);
    } catch (e) {
      if (!silent) setError(e instanceof Error ? e.message : "Failed to load group data.");
    } finally {
      if (!silent) setLoading(false);
    }
  }

  // Balances follow the expenses: when an expense is added (by you or by another member), the dashboard
  // picks it up when the window regains focus and every 15 seconds.
  useEffect(() => {
    if (!groupId) return;
    const refresh = () => {
      if (document.visibilityState === "visible" && busyKey === null && cardFor === null) {
        void loadGroup(groupId, true, true);
      }
    };
    const timer = setInterval(refresh, 15000);
    window.addEventListener("focus", refresh);
    return () => {
      clearInterval(timer);
      window.removeEventListener("focus", refresh);
    };
    // loadGroup only uses setters and the id passed to it: restarting the timer when these values change is enough.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [groupId, busyKey, cardFor]);

  const unreadCount = notifications.filter((n) => !n.read).length;

  // The text is built here from the facts stored by the backend (type, other member, amount).
  function notificationText(n: NotificationItem) {
    const who = n.otherId ? memberName(n.otherId) : "Someone";
    const signed = `${n.amount >= 0 ? "+" : "-"}${money(Math.abs(n.amount))}`;
    switch (n.type) {
      case "CASH_DECLARED":
        return `${who} says they paid you ${money(n.amount)} in cash. Confirm it once you have the money.`;
      case "CASH_CONFIRMED":
        return `${who} confirmed that they received your ${money(n.amount)} cash payment.`;
      case "CASH_REJECTED":
        return `${who} says they did not receive your ${money(n.amount)} cash payment. The debt stays open.`;
      case "CARD_PAID":
        return `${who} paid you ${money(n.amount)} by bank card.`;
      case "EXPENSE_ADDED":
        return `A new expense was added. Your balance changes by ${signed}.`;
      case "EXPENSE_UPDATED":
        return `An expense was corrected. Your balance changes by ${signed}.`;
    }
  }

  async function markAllNotificationsRead() {
    try {
      await api<unknown>(`/api/groups/${encodeURIComponent(groupId)}/notifications/read-all`, { method: "POST" });
      setNotifications((current) => current.map((n) => ({ ...n, read: true })));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Notifications could not be updated.");
    }
  }

  const keyOf = (transfer: Transfer) => `${transfer.debtorId}-${transfer.creditorId}`;
  // Amount typed for this debt (empty = everything that is left).
  const amountFor = (transfer: Transfer) => {
    const typed = (amounts[keyOf(transfer)] ?? "").trim();
    return typed ? Number(typed.replace(",", ".")) : remainingFor(transfer);
  };

  // Same checks for both payment methods.
  function checkAmount(transfer: Transfer, amount: number) {
    if (!Number.isFinite(amount) || amount <= 0) {
      setError("Enter a positive amount.");
      return false;
    }
    if (amount > remainingFor(transfer) + 0.001) {
      setError(`You can pay at most ${money(remainingFor(transfer))}.`);
      return false;
    }
    return true;
  }

  // CASH, creditor side: "I received the cash" ticked directly. Confirmed at once, balances change.
  async function confirmCashReceived(transfer: Transfer, amount: number) {
    const key = keyOf(transfer);
    setError("");
    setMessage("");
    if (!checkAmount(transfer, amount)) return;
    setBusyKey(key);
    try {
      await api<Settlement>(`/api/groups/${encodeURIComponent(groupId)}/settlements/cash-received`, {
        method: "POST",
        body: JSON.stringify({ debtorId: transfer.debtorId, creditorId: transfer.creditorId, amount }),
      });
      setAmounts((current) => ({ ...current, [key]: "" }));
      setReceived((current) => ({ ...current, [key]: false }));
      setMessage(`Cash reception of ${money(amount)} confirmed. Balances are updated.`);
      await loadGroup(groupId, true);
    } catch (e) {
      setError(e instanceof Error ? e.message : "The reception could not be confirmed.");
    } finally {
      setBusyKey(null);
    }
  }

  // CARD: open the card form once the amount is valid.
  function openCardForm(transfer: Transfer) {
    setError("");
    setMessage("");
    if (checkAmount(transfer, amountFor(transfer))) setCardFor(keyOf(transfer));
  }

  // CARD: the debtor pays in the app. The payment is confirmed at once and the balances change.
  async function payByCard(transfer: Transfer, amount: number, card: CardDetails) {
    const key = keyOf(transfer);
    setError("");
    setMessage("");
    if (!checkAmount(transfer, amount)) return;
    setBusyKey(key);
    try {
      await api<Settlement>(`/api/groups/${encodeURIComponent(groupId)}/settlements/card`, {
        method: "POST",
        body: JSON.stringify({ debtorId: transfer.debtorId, creditorId: transfer.creditorId, amount, ...card }),
      });
      setAmounts((current) => ({ ...current, [key]: "" }));
      setCardFor(null);
      setMessage(`You paid ${money(amount)} to ${memberName(transfer.creditorId)} by card. Balances are updated.`);
      await loadGroup(groupId, true);
    } catch (e) {
      setError(e instanceof Error ? e.message : "The card payment could not be completed.");
    } finally {
      setBusyKey(null);
    }
  }

  // CASH: the debtor says "I paid in cash": the whole debt or a part of it.
  // The money is handed over outside the app; the repayment then waits for the creditor's confirmation.
  async function declareRepayment(transfer: Transfer, amount: number) {
    const key = keyOf(transfer);
    setError("");
    setMessage("");
    if (!checkAmount(transfer, amount)) return;
    setBusyKey(key);
    try {
      await api<Settlement>(`/api/groups/${encodeURIComponent(groupId)}/settlements`, {
        method: "POST",
        body: JSON.stringify({ debtorId: transfer.debtorId, creditorId: transfer.creditorId, amount }),
      });
      setAmounts((current) => ({ ...current, [key]: "" }));
      setMessage(`Cash repayment of ${money(amount)} declared. ${memberName(transfer.creditorId)} now has to confirm that they received it.`);
      await loadGroup(groupId, true);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not declare the repayment.");
    } finally {
      setBusyKey(null);
    }
  }

  // The creditor confirms (balances change) or rejects (the debt stays open).
  async function decide(settlement: Settlement, action: "confirm" | "reject") {
    setBusyKey(settlement.id);
    setError("");
    setMessage("");
    try {
      await api<Settlement>(`/api/settlements/${encodeURIComponent(settlement.id)}/${action}`, { method: "POST" });
      setMessage(action === "confirm" ? "Cash reception confirmed. Balances are updated." : "Repayment rejected. The debt stays open.");
      await loadGroup(groupId, true);
    } catch (e) {
      setError(e instanceof Error ? e.message : "The operation could not be completed.");
    } finally {
      setBusyKey(null);
    }
  }

  const pendingBetween = (debtorId: string, creditorId: string) =>
    pending.filter((s) => s.debtorId === debtorId && s.creditorId === creditorId);
  // What is still owed once the repayments already declared are taken into account (in cents, to avoid 0.1 + 0.2 issues).
  const remainingFor = (transfer: Transfer) =>
    Math.max(
      0,
      Math.round(transfer.amount * 100) -
        pendingBetween(transfer.debtorId, transfer.creditorId).reduce((sum, s) => sum + Math.round(s.amount * 100), 0),
    ) / 100;

  const iMustPay = transfers.filter((t) => t.debtorId === me);
  const oweMe = transfers.filter((t) => t.creditorId === me);
  const toConfirm = pending.filter((s) => s.creditorId === me);
  const othersPending = pending.filter((s) => s.debtorId !== me && s.creditorId !== me);
  const groupLoaded = Object.keys(balances).length > 0 || transfers.length > 0;

  return (
    <main className="sw-dashboard">
      <section className="sw-dashboard-heading">
        <h1>Balances</h1>
        <p className="text-(--sw-muted) mt-1">See who owes whom in your groups and settle up.</p>
      </section>

      {/* GROUP SELECTION */}
      <section className="sw-panel p-6">
        <h3 className="font-semibold mb-3">Select a group</h3>

        {availableGroups.length > 0 ? (
          <select
            className="w-full border rounded-lg px-4 py-3 bg-white"
            value={groupId}
            onChange={(e) => {
              setGroupId(e.target.value);
              if (e.target.value) void loadGroup(e.target.value);
            }}
          >
            <option value="">Choose a group</option>
            {availableGroups.map((group) => (
              <option key={group.id} value={group.id}>
                {group.name} · {group.currency}
              </option>
            ))}
          </select>
        ) : (
          <p className="text-(--sw-muted)">
            {groupsLoadError ? `Groups could not be loaded: ${groupsLoadError}` : "You have no groups yet. Create one in Groups."}
          </p>
        )}
      </section>

      {/* MESSAGES */}
      {error && <div className="bg-red-50 text-red-700 border border-red-200 p-4 rounded-lg">{error}</div>}
      {message && <div className="bg-emerald-50 text-emerald-700 border border-emerald-200 p-4 rounded-lg">{message}</div>}

      {/* NOTIFICATIONS: what happened on your balances and repayments */}
      {selectedGroup && groupLoaded && (
        <section id="notifications" className="sw-panel p-6">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
            <h3 className="text-xl font-bold">
              Notifications
              {unreadCount > 0 && (
                <span className="ml-2 rounded-full bg-(--sw-sun) px-2 py-0.5 text-xs font-bold">{unreadCount} new</span>
              )}
            </h3>
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={() => void markAllNotificationsRead()}
                className="rounded-lg px-3 py-1 text-sm font-semibold hover:bg-(--sw-mint)"
              >
                Mark all as read
              </button>
            )}
          </div>
          {notifications.length === 0 ? (
            <p className="text-(--sw-muted)">Nothing yet. You will be told here when an expense changes your balance or when a payment concerns you.</p>
          ) : (
            <>
              <ul className="space-y-2">
                {(showAllNotifications ? notifications : notifications.slice(0, 5)).map((n) => (
                  <li
                    key={n.id}
                    className={`rounded-xl border p-3 ${n.read ? "" : "border-(--sw-sun) bg-(--sw-sun-soft)"}`}
                  >
                    <p className={n.read ? "" : "font-semibold"}>{notificationText(n)}</p>
                    <p className="text-xs text-(--sw-muted) mt-1">{new Date(n.createdAt).toLocaleString("en-GB")}</p>
                  </li>
                ))}
              </ul>
              {notifications.length > 5 && (
                <button
                  type="button"
                  onClick={() => setShowAllNotifications((v) => !v)}
                  className="mt-3 text-sm font-semibold underline"
                >
                  {showAllNotifications ? "Show fewer" : `Show all (${notifications.length})`}
                </button>
              )}
            </>
          )}
        </section>
      )}

      {/* YOUR REPAYMENTS: depends on whether you owe money or are owed money */}
      {selectedGroup && groupLoaded && (
        <section id="repayments" className="sw-panel p-6">
          <h3 className="text-xl font-bold mb-1">Your repayments</h3>
          <p className="text-sm text-(--sw-muted) mb-5">
            Repay in cash (the person you pay confirms they received it) or directly by bank card.
          </p>

          {iMustPay.length === 0 && oweMe.length === 0 && toConfirm.length === 0 && (
            <p className="rounded-lg bg-emerald-50 text-emerald-700 p-4 font-medium">You are settled up in this group.</p>
          )}

          <div className="space-y-3">
            {/* CASH, creditor side: tick the box to confirm that the cash was really received. */}
            {toConfirm.map((settlement) => (
              <div key={settlement.id} className="rounded-xl border border-(--sw-sun) bg-(--sw-sun-soft) p-4 space-y-3">
                <p>
                  <strong>{memberName(settlement.debtorId)}</strong> says they handed you{" "}
                  <strong>{money(settlement.amount)}</strong> in cash.
                </p>
                <label className="flex items-start gap-2 text-sm font-medium">
                  <input
                    type="checkbox"
                    checked={received[settlement.id] ?? false}
                    onChange={(e) => setReceived((current) => ({ ...current, [settlement.id]: e.target.checked }))}
                    className="mt-0.5 h-4 w-4"
                  />
                  <span>
                    I received {money(settlement.amount)} in cash from {memberName(settlement.debtorId)}
                  </span>
                </label>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => void decide(settlement, "confirm")}
                    disabled={busyKey !== null || !received[settlement.id]}
                    className="sw-primary rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
                  >
                    Confirm reception
                  </button>
                  <button
                    type="button"
                    onClick={() => void decide(settlement, "reject")}
                    disabled={busyKey !== null}
                    className="rounded-lg px-4 py-2 font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50"
                  >
                    I did not receive it
                  </button>
                </div>
              </div>
            ))}

            {/* Debtor side: choose the payment method (cash or bank card), then pay. */}
            {iMustPay.map((transfer) => {
              const waiting = pendingBetween(transfer.debtorId, transfer.creditorId);
              const remaining = remainingFor(transfer);
              const key = keyOf(transfer);
              const typed = amounts[key] ?? "";
              const creditorName = memberName(transfer.creditorId);
              const method = methods[key];
              return (
                <div key={key} className="rounded-xl border p-4">
                  <p>
                    You owe <strong>{creditorName}</strong>{" "}
                    <strong className="sw-negative">{money(transfer.amount)}</strong>
                  </p>

                  {remaining > 0 && (
                    <div className="mt-3 space-y-3">
                      <fieldset>
                        <legend className="text-sm font-semibold mb-2">How do you want to pay?</legend>
                        <div className="grid gap-2 sm:grid-cols-2">
                          {(
                            [
                              ["CASH", "Cash", "You hand the money to " + creditorName + " yourself. They confirm in the app that they received it."],
                              ["CARD", "Bank card", "You pay now in the app. The balances are updated immediately."],
                            ] as [PaymentMethod, string, string][]
                          ).map(([value, title, help]) => (
                            <label
                              key={value}
                              className={`cursor-pointer rounded-xl border p-3 ${method === value ? "border-(--sw-forest) bg-(--sw-mint)" : ""}`}
                            >
                              <span className="flex items-center gap-2 font-semibold">
                                <input
                                  type="radio"
                                  name={`method-${key}`}
                                  checked={method === value}
                                  onChange={() => {
                                    setMethods((current) => ({ ...current, [key]: value }));
                                    if (value === "CASH") setCardFor(null);
                                  }}
                                />
                                {title}
                              </span>
                              <span className="block text-xs text-(--sw-muted) mt-1">{help}</span>
                            </label>
                          ))}
                        </div>
                      </fieldset>

                      <div className="flex flex-wrap items-center gap-2">
                        <label htmlFor={`amount-${key}`} className="text-sm text-(--sw-muted)">
                          Amount
                        </label>
                        <input
                          id={`amount-${key}`}
                          inputMode="decimal"
                          placeholder={remaining.toFixed(2)}
                          value={typed}
                          onChange={(e) => setAmounts((current) => ({ ...current, [key]: e.target.value }))}
                          className="w-28 rounded-lg border px-3 py-2 text-right tabular-nums"
                        />
                        <button
                          type="button"
                          onClick={() => {
                            if (method === "CASH") void declareRepayment(transfer, amountFor(transfer));
                            if (method === "CARD") openCardForm(transfer);
                          }}
                          disabled={busyKey !== null || !method}
                          className="sw-primary rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
                        >
                          {!method
                            ? "Choose a payment method"
                            : method === "CASH"
                              ? busyKey === key
                                ? "Declaring..."
                                : "I paid in cash"
                              : "Pay by card"}
                        </button>
                      </div>
                      <p className="text-xs text-(--sw-muted)">Leave the amount empty to repay everything, or enter a part of it.</p>
                    </div>
                  )}

                  {remaining <= 0 && (
                    <p className="mt-2 text-xs text-(--sw-muted)">
                      Everything is declared · waiting for {creditorName} to confirm.
                    </p>
                  )}

                  {cardFor === key && remaining > 0 && method === "CARD" && (
                    <CardPaymentForm
                      amountLabel={money(amountFor(transfer))}
                      creditorName={creditorName}
                      busy={busyKey === key}
                      onPay={(card) => void payByCard(transfer, amountFor(transfer), card)}
                      onCancel={() => setCardFor(null)}
                    />
                  )}

                  {waiting.length > 0 && (
                    <ul className="mt-2 space-y-1 text-sm text-(--sw-muted)">
                      {waiting.map((s) => (
                        <li key={s.id}>
                          {money(s.amount)} paid in cash · waiting for {creditorName} to confirm
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              );
            })}

            {/* Creditor side: say how you are being paid. Cash is confirmed here; a card payment is made by the debtor. */}
            {oweMe
              .filter((transfer) => remainingFor(transfer) > 0)
              .map((transfer) => {
                const key = keyOf(transfer);
                const debtorName = memberName(transfer.debtorId);
                const method = methods[key];
                return (
                  <div key={key} className="rounded-xl border p-4">
                    <p>
                      <strong>{debtorName}</strong> owes you{" "}
                      <strong className="sw-positive">{money(remainingFor(transfer))}</strong>
                      {remainingFor(transfer) < transfer.amount && " (not counting the repayment waiting for your confirmation)"}
                    </p>

                    <fieldset className="mt-3">
                      <legend className="text-sm font-semibold mb-2">How is {debtorName} paying you?</legend>
                      <div className="grid gap-2 sm:grid-cols-2">
                        {(
                          [
                            ["CASH", "Cash", `${debtorName} hands you the money. You tick the box below once you have it.`],
                            ["CARD", "Bank card", `${debtorName} pays in the app from their own account. The balances update by themselves.`],
                          ] as [PaymentMethod, string, string][]
                        ).map(([value, title, help]) => (
                          <label
                            key={value}
                            className={`cursor-pointer rounded-xl border p-3 ${method === value ? "border-(--sw-forest) bg-(--sw-mint)" : ""}`}
                          >
                            <span className="flex items-center gap-2 font-semibold">
                              <input
                                type="radio"
                                name={`creditor-method-${key}`}
                                checked={method === value}
                                onChange={() => setMethods((current) => ({ ...current, [key]: value }))}
                              />
                              {title}
                            </span>
                            <span className="block text-xs text-(--sw-muted) mt-1">{help}</span>
                          </label>
                        ))}
                      </div>
                    </fieldset>

                    {method === "CASH" && (
                      <div className="mt-3 flex flex-wrap items-center gap-3">
                        <label className="flex items-center gap-2 text-sm font-medium">
                          <input
                            type="checkbox"
                            checked={received[key] ?? false}
                            onChange={(e) => setReceived((current) => ({ ...current, [key]: e.target.checked }))}
                            className="h-4 w-4"
                          />
                          <span>I received cash from {debtorName}</span>
                        </label>
                        <input
                          aria-label="Amount received in cash"
                          inputMode="decimal"
                          placeholder={remainingFor(transfer).toFixed(2)}
                          value={amounts[key] ?? ""}
                          onChange={(e) => setAmounts((current) => ({ ...current, [key]: e.target.value }))}
                          className="w-28 rounded-lg border px-3 py-2 text-right tabular-nums"
                        />
                        <button
                          type="button"
                          onClick={() => void confirmCashReceived(transfer, amountFor(transfer))}
                          disabled={busyKey !== null || !received[key]}
                          className="sw-primary rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
                        >
                          Confirm reception
                        </button>
                      </div>
                    )}

                    {method === "CARD" && (
                      <p className="mt-3 rounded-lg bg-(--sw-mint) p-3 text-sm">
                        Nothing to do: as soon as {debtorName} pays by card, the payment shows up as Confirmed in the history
                        and the balances change.
                      </p>
                    )}
                  </div>
                );
              })}
          </div>

          {othersPending.length > 0 && (
            <div className="mt-6">
              <h4 className="font-semibold mb-2">Other repayments waiting for confirmation</h4>
              <ul className="text-sm text-(--sw-muted) space-y-1">
                {othersPending.map((s) => (
                  <li key={s.id}>
                    {memberName(s.debtorId)} → {memberName(s.creditorId)} : {money(s.amount)} (cash)
                  </li>
                ))}
              </ul>
            </div>
          )}
        </section>
      )}

      {/* PAYMENT HISTORY: follow the state of every repayment */}
      {selectedGroup && groupLoaded && (
        <section id="settlements" className="sw-panel p-6">
          <h3 className="text-xl font-bold mb-1">Payment history</h3>
          <p className="text-sm text-(--sw-muted) mb-4">Follow the state of the repayments in this group.</p>
          {history.length === 0 ? (
            <p className="text-(--sw-muted)">No repayment yet.</p>
          ) : (
            <ul className="divide-y">
              {history.map(({ settlement: s, createdAt }) => {
                const waitingStatus = s.status === "PENDING";
                const badge = waitingStatus
                  ? "Waiting for confirmation"
                  : s.status === "CONFIRMED"
                    ? "Confirmed"
                    : "Rejected";
                const badgeClass = waitingStatus
                  ? "bg-(--sw-sun-soft) text-(--sw-ink)"
                  : s.status === "CONFIRMED"
                    ? "bg-(--sw-mint) text-(--sw-forest)"
                    : "bg-(--sw-danger-soft) text-(--sw-danger)";
                return (
                  <li key={s.id} className="py-3 flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <p className="font-medium">
                        {nameOrYou(s.debtorId)} → {nameOrYou(s.creditorId)}
                      </p>
                      <p className="text-xs text-(--sw-muted)">
                        {s.method === "CARD" ? "Bank card" : "Cash"}
                        {createdAt ? ` · ${new Date(createdAt).toLocaleString("en-GB")}` : ""}
                      </p>
                    </div>
                    <div className="flex items-center gap-3">
                      <strong>{money(s.amount)}</strong>
                      <span className={`rounded-full px-3 py-1 text-xs font-semibold ${badgeClass}`}>{badge}</span>
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </section>
      )}

      {/* MEMBER BALANCES */}
      <section id="balances">
        <h3 className="text-xl font-bold mb-4">Member balances</h3>

        {Object.keys(balances).length === 0 ? (
          <p className="text-(--sw-muted) bg-white rounded-xl p-6 border">
            {loading ? "Loading..." : selectedGroup ? "No expenses yet in this group." : "Select a group to view its balances."}
          </p>
        ) : (
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {Object.entries(balances).map(([member, balance]) => (
              <article key={member} className={`sw-panel p-5 ${member === me ? "ring-2 ring-(--sw-sun)" : ""}`}>
                <p className="text-sm text-(--sw-muted)">{member === me ? "You" : "Member"}</p>
                <p className="font-semibold">{memberName(member)}</p>
                <p className={`text-2xl font-bold mt-3 ${balance < 0 ? "text-red-600" : "text-emerald-600"}`}>
                  {money(balance)}
                </p>
                <p className="text-xs text-(--sw-muted) mt-1">
                  {balance < 0 ? "Owes money" : balance > 0 ? "Is owed money" : "Settled"}
                </p>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* SUGGESTED TRANSFERS */}
      <section id="transfers">
        <h3 className="text-xl font-bold mb-4">Suggested transfers</h3>
        <p className="text-sm text-(--sw-muted) mb-3">The fewest payments that settle the whole group.</p>

        <div className="sw-panel overflow-hidden">
          {transfers.length === 0 ? (
            <p className="p-6 text-(--sw-muted)">No transfers to display.</p>
          ) : (
            <div className="divide-y">
              {transfers.map((transfer, index) => (
                <div key={`${transfer.debtorId}-${transfer.creditorId}-${index}`} className="p-5 flex flex-wrap justify-between gap-3">
                  <div>
                    <p className="font-medium">{nameOrYou(transfer.debtorId)}</p>
                    <p className="text-sm text-(--sw-muted)">
                      {transfer.debtorId === me ? "pay" : "pays"} {nameOrYou(transfer.creditorId)}
                    </p>
                  </div>
                  <strong className="text-(--sw-forest)">{money(transfer.amount)}</strong>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>

      <footer className="text-center text-sm text-(--sw-muted) py-6">ShareWise · Student Project</footer>
    </main>
  );
}
