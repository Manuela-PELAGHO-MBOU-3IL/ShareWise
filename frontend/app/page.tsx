"use client";

import { useEffect, useState } from "react";
import { fetchGroups, type Group } from "@/lib/groups";
import { readResponse } from "@/lib/http";

type Transfer = {
  debtorId: string;
  creditorId: string;
  amount: number;
};

type Settlement = {
  id: string;
  groupId: string;
  debtorId: string;
  creditorId: string;
  amount: number;
  status: string;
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

  const [loading, setLoading] = useState(false);
  const [busyKey, setBusyKey] = useState<string | null>(null);
  // Amount typed for each "you owe" line (empty = the whole remaining amount).
  const [amounts, setAmounts] = useState<Record<string, string>>({});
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

  async function loadGroup(requestedGroupId = groupId, keepMessage = false) {
    const id = requestedGroupId.trim();
    if (!id) {
      setError("Select a group first.");
      return;
    }

    setGroupId(id);
    setLoading(true);
    setError("");
    if (!keepMessage) setMessage("");

    try {
      const encoded = encodeURIComponent(id);
      const [balanceData, transferData, pendingData] = await Promise.all([
        api<Record<string, number>>(`/api/groups/${encoded}/balances`),
        api<Transfer[]>(`/api/groups/${encoded}/transfers`),
        api<Settlement[]>(`/api/groups/${encoded}/settlements`),
      ]);
      setBalances(balanceData);
      setTransfers(transferData);
      setPending(pendingData);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Failed to load group data.");
    } finally {
      setLoading(false);
    }
  }

  // The debtor says "I paid": the whole debt or a part of it.
  // The repayment then waits for the creditor's confirmation.
  async function declareRepayment(transfer: Transfer, amount: number) {
    const key = `${transfer.debtorId}-${transfer.creditorId}`;
    setError("");
    setMessage("");
    if (!Number.isFinite(amount) || amount <= 0) {
      setError("Enter a positive amount.");
      return;
    }
    if (amount > remainingFor(transfer) + 0.001) {
      setError(`You can declare at most ${money(remainingFor(transfer))}.`);
      return;
    }
    setBusyKey(key);
    try {
      await api<Settlement>(`/api/groups/${encodeURIComponent(groupId)}/settlements`, {
        method: "POST",
        body: JSON.stringify({ debtorId: transfer.debtorId, creditorId: transfer.creditorId, amount }),
      });
      setAmounts((current) => ({ ...current, [key]: "" }));
      setMessage(`Repayment of ${money(amount)} declared. ${memberName(transfer.creditorId)} now has to confirm it.`);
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
      setMessage(action === "confirm" ? "Repayment confirmed. Balances are updated." : "Repayment rejected. The debt stays open.");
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
        <h1>Dashboard</h1>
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

      {/* YOUR REPAYMENTS: depends on whether you owe money or are owed money */}
      {selectedGroup && groupLoaded && (
        <section id="settlements" className="sw-panel p-6">
          <h3 className="text-xl font-bold mb-1">Your repayments</h3>
          <p className="text-sm text-(--sw-muted) mb-5">
            The person who owes money declares the payment; the person who receives it confirms.
          </p>

          {iMustPay.length === 0 && oweMe.length === 0 && toConfirm.length === 0 && (
            <p className="rounded-lg bg-emerald-50 text-emerald-700 p-4 font-medium">You are settled up in this group.</p>
          )}

          <div className="space-y-3">
            {toConfirm.map((settlement) => (
              <div key={settlement.id} className="rounded-xl border border-(--sw-sun) bg-(--sw-sun-soft) p-4 flex flex-wrap items-center gap-3">
                <p className="flex-1 min-w-48">
                  <strong>{memberName(settlement.debtorId)}</strong> says they paid you{" "}
                  <strong>{money(settlement.amount)}</strong>. Did you receive it?
                </p>
                <button
                  type="button"
                  onClick={() => void decide(settlement, "confirm")}
                  disabled={busyKey !== null}
                  className="sw-primary rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
                >
                  Yes, confirm
                </button>
                <button
                  type="button"
                  onClick={() => void decide(settlement, "reject")}
                  disabled={busyKey !== null}
                  className="rounded-lg px-4 py-2 font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50"
                >
                  No, reject
                </button>
              </div>
            ))}

            {iMustPay.map((transfer) => {
              const waiting = pendingBetween(transfer.debtorId, transfer.creditorId);
              const remaining = remainingFor(transfer);
              const key = `${transfer.debtorId}-${transfer.creditorId}`;
              const typed = amounts[key] ?? "";
              return (
                <div key={key} className="rounded-xl border p-4">
                  <div className="flex flex-wrap items-center gap-3">
                    <p className="flex-1 min-w-48">
                      You owe <strong>{memberName(transfer.creditorId)}</strong>{" "}
                      <strong className="sw-negative">{money(transfer.amount)}</strong>
                    </p>
                    {remaining > 0 && (
                      <form
                        className="flex items-center gap-2"
                        onSubmit={(e) => {
                          e.preventDefault();
                          void declareRepayment(transfer, typed.trim() ? Number(typed.replace(",", ".")) : remaining);
                        }}
                      >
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
                          type="submit"
                          disabled={busyKey !== null}
                          className="sw-accent rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
                        >
                          {busyKey === key ? "Declaring..." : `I paid ${memberName(transfer.creditorId)}`}
                        </button>
                      </form>
                    )}
                  </div>
                  <p className="mt-1 text-xs text-(--sw-muted)">
                    {remaining > 0
                      ? "Leave the amount empty to repay everything, or enter a part of it."
                      : `Everything is declared · waiting for ${memberName(transfer.creditorId)} to confirm.`}
                  </p>
                  {waiting.length > 0 && (
                    <ul className="mt-2 space-y-1 text-sm text-(--sw-muted)">
                      {waiting.map((s) => (
                        <li key={s.id}>
                          {money(s.amount)} declared · waiting for {memberName(transfer.creditorId)} to confirm
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              );
            })}

            {oweMe
              .filter((transfer) => remainingFor(transfer) > 0)
              .map((transfer) => (
                <div key={`${transfer.debtorId}-${transfer.creditorId}`} className="rounded-xl border p-4">
                  <p>
                    <strong>{memberName(transfer.debtorId)}</strong> owes you{" "}
                    <strong className="sw-positive">{money(remainingFor(transfer))}</strong>
                    {remainingFor(transfer) < transfer.amount && " (not counting the repayment waiting for your confirmation)"}
                  </p>
                  <p className="text-sm text-(--sw-muted) mt-1">
                    When they pay you, they declare it here and you confirm it.
                  </p>
                </div>
              ))}
          </div>

          {othersPending.length > 0 && (
            <div className="mt-6">
              <h4 className="font-semibold mb-2">Other repayments waiting for confirmation</h4>
              <ul className="text-sm text-(--sw-muted) space-y-1">
                {othersPending.map((s) => (
                  <li key={s.id}>
                    {memberName(s.debtorId)} → {memberName(s.creditorId)} : {money(s.amount)}
                  </li>
                ))}
              </ul>
            </div>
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
