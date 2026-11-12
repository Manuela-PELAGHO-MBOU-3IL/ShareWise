
"use client";

import { useEffect, useState, type FormEvent } from "react";
import { fetchGroups, type Group } from "@/lib/groups";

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

export default function Home() {
  const [groupId, setGroupId] = useState("");
  const [availableGroups, setAvailableGroups] = useState<Group[]>([]);
  const [groupsLoadError, setGroupsLoadError] = useState("");
  const [balances, setBalances] = useState<Record<string, number>>({});
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [selectedTransfer, setSelectedTransfer] = useState("0");
  const [settlement, setSettlement] = useState<Settlement | null>(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function api<T>(
    url: string,
    options?: RequestInit
  ): Promise<T> {
    const response = await fetch(url, {
      ...options,
      headers: {
        "Content-Type": "application/json",
        ...options?.headers,
      },
    });

    const text = await response.text();
    const data = text ? JSON.parse(text) : null;

    if (!response.ok) {
      throw new Error(
        data?.message ||
        data?.error ||
        `Request failed (${response.status})`
      );
    }

    return data as T;
  }

  const selectedGroup = availableGroups.find(
    (group) => group.id === groupId
  );

  const money = (value: number) =>
    new Intl.NumberFormat("en-GB", {
      style: "currency",
      currency: selectedGroup?.currency || "EUR",
    }).format(value);

  const currentTransfer = transfers[Number(selectedTransfer)];

  // Display member names instead of UUIDs.
  const memberName = (memberId: string) => {
    const member = selectedGroup?.members.find(
      (member) => member.id === memberId
    );

    return member?.displayName || "Unknown member";
  };

  useEffect(() => {
    fetchGroups()
      .then((data) => {
        setAvailableGroups(data);
        setGroupsLoadError("");
      })
      .catch((e: Error) => {
        setGroupsLoadError(e.message);
      });
  }, []);

  async function loadGroup(
    requestedGroupId = groupId,
    preserveSettlement = false
  ) {
    const id = requestedGroupId.trim();

    if (!id) {
      setError("Select a group first.");
      return;
    }

    setGroupId(id);
    setLoading(true);
    setError("");
    setMessage("");

    try {
      const [balanceData, transferData] = await Promise.all([
        api<Record<string, number>>(
          `/api/groups/${encodeURIComponent(id)}/balances`
        ),
        api<Transfer[]>(
          `/api/groups/${encodeURIComponent(id)}/transfers`
        ),
      ]);

      setBalances(balanceData);
      setTransfers(transferData);
      setSelectedTransfer("0");

      if (!preserveSettlement) {
        setSettlement(null);
      }

      setMessage("Group data loaded successfully.");
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Failed to load group data."
      );
    } finally {
      setLoading(false);
    }
  }

  async function declareSettlement(e: FormEvent) {
    e.preventDefault();

    setError("");
    setMessage("");

    if (!currentTransfer) {
      setError("No transfers are available for this group.");
      return;
    }

    setLoading(true);

    try {
      const result = await api<Settlement>(
        `/api/groups/${encodeURIComponent(groupId.trim())}/settlements`,
        {
          method: "POST",
          body: JSON.stringify({
            debtorId: currentTransfer.debtorId,
            creditorId: currentTransfer.creditorId,
            amount: currentTransfer.amount,
          }),
        }
      );

      setSettlement(result);
      setMessage("Settlement declared successfully.");
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not declare the settlement."
      );
    } finally {
      setLoading(false);
    }
  }

  async function decideSettlement(
    action: "confirm" | "reject"
  ) {
    if (!settlement) return;

    if (settlement.status !== "PENDING") {
      setError("This settlement has already been processed.");
      return;
    }

    setError("");
    setMessage("");
    setLoading(true);

    try {
      // Keep using the complete UUID for the API request.
      const result = await api<Settlement>(
        `/api/settlements/${encodeURIComponent(settlement.id)}/${action}`,
        {
          method: "POST",
          body: JSON.stringify({
            actorId: settlement.creditorId,
          }),
        }
      );

      // Refresh balances and transfers without clearing the settlement.
      await loadGroup(groupId, true);

      // Keep the updated settlement visible.
      setSettlement(result);

      setMessage(
        action === "confirm"
          ? "Settlement confirmed successfully."
          : "Settlement rejected successfully."
      );
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "The operation could not be completed."
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="sw-dashboard">

      <section className="sw-dashboard-heading">
        <h1>Dashboard</h1>
        <p className="text-(--sw-muted) mt-1">
          View your group balances and manage repayments.
        </p>
      </section>

      {/* GROUP SELECTION */}
      <section className="sw-panel p-6">
        <h3 className="font-semibold mb-3">Select a group</h3>

        <div className="flex flex-col sm:flex-row gap-3">
          {availableGroups.length > 0 ? (
            <select
              className="flex-1 border rounded-lg px-4 py-3 bg-white"
              value={groupId}
              onChange={(e) => {
                setGroupId(e.target.value);

                if (e.target.value) {
                  void loadGroup(e.target.value);
                }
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
            <input
              className="flex-1 border rounded-lg px-4 py-3"
              placeholder="Group ID"
              value={groupId}
              onChange={(e) => setGroupId(e.target.value)}
            />
          )}

          <button
            onClick={() => void loadGroup()}
            disabled={loading}
            className="sw-primary rounded-lg px-6 py-3 disabled:opacity-50"
          >
            {loading ? "Loading..." : "Load group"}
          </button>
        </div>

        {groupsLoadError && availableGroups.length === 0 && (
          <p className="mt-2 text-sm text-(--sw-muted)">
            The group list is unavailable. You can still enter a group ID manually.
          </p>
        )}
      </section>

      {/* MESSAGES */}
      {error && (
        <div className="bg-red-50 text-red-700 border border-red-200 p-4 rounded-lg">
          {error}
        </div>
      )}

      {message && (
        <div className="bg-emerald-50 text-emerald-700 border border-emerald-200 p-4 rounded-lg">
          {message}
        </div>
      )}

      {/* MEMBER BALANCES */}
      <section id="balances">
        <h3 className="text-xl font-bold mb-4">
          Member balances
        </h3>

        {Object.keys(balances).length === 0 ? (
          <p className="text-(--sw-muted) bg-white rounded-xl p-6 border">
            Load a group to view its balances.
          </p>
        ) : (
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {Object.entries(balances).map(([member, balance]) => (
              <article key={member} className="sw-panel p-5">
                <p className="text-sm text-(--sw-muted)">
                  Member
                </p>

                <p className="font-semibold">
                  {memberName(member)}
                </p>

                <p
                  className={`text-2xl font-bold mt-3 ${
                    balance < 0
                      ? "text-red-600"
                      : "text-emerald-600"
                  }`}
                >
                  {money(balance)}
                </p>

                <p className="text-xs text-(--sw-muted) mt-1">
                  {balance < 0
                    ? "Owes money"
                    : balance > 0
                    ? "Is owed money"
                    : "Settled"}
                </p>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* SUGGESTED TRANSFERS */}
      <section id="transfers">
        <h3 className="text-xl font-bold mb-4">
          Suggested transfers
        </h3>

        <div className="sw-panel overflow-hidden">
          {transfers.length === 0 ? (
            <p className="p-6 text-(--sw-muted)">
              No transfers to display.
            </p>
          ) : (
            <div className="divide-y">
              {transfers.map((transfer, index) => (
                <div
                  key={`${transfer.debtorId}-${transfer.creditorId}-${index}`}
                  className="p-5 flex flex-wrap justify-between gap-3"
                >
                  <div>
                    <p className="font-medium">
                      {memberName(transfer.debtorId)}
                    </p>

                    <p className="text-sm text-(--sw-muted)">
                      pays {memberName(transfer.creditorId)}
                    </p>
                  </div>

                  <strong className="text-(--sw-forest)">
                    {money(transfer.amount)}
                  </strong>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* SETTLEMENTS */}
      <section
        id="settlements"
        className="grid lg:grid-cols-2 gap-6"
      >

        {/* DECLARE SETTLEMENT */}
        <div className="sw-panel p-6">
          <h3 className="text-xl font-bold mb-4">
            Declare a settlement
          </h3>

          {transfers.length === 0 ? (
            <p className="text-(--sw-muted)">
              There are no repayments to declare at the moment.
            </p>
          ) : (
            <form
              onSubmit={declareSettlement}
              className="space-y-4"
            >
              <div>
                <label className="block text-sm font-medium mb-2">
                  Select a transfer
                </label>

                <select
                  className="w-full border rounded-lg p-3"
                  value={selectedTransfer}
                  onChange={(e) =>
                    setSelectedTransfer(e.target.value)
                  }
                >
                  {transfers.map((transfer, index) => (
                    <option key={index} value={String(index)}>
                      {memberName(transfer.debtorId)} →{" "}
                      {memberName(transfer.creditorId)} :{" "}
                      {money(transfer.amount)}
                    </option>
                  ))}
                </select>
              </div>

              {currentTransfer && (
                <div
                  className="rounded-lg p-4 space-y-2"
                  style={{ background: "var(--sw-mint)" }}
                >
                  <p>
                    <strong>Debtor:</strong>{" "}
                    {memberName(currentTransfer.debtorId)}
                  </p>

                  <p>
                    <strong>Creditor:</strong>{" "}
                    {memberName(currentTransfer.creditorId)}
                  </p>

                  <p>
                    <strong>Amount:</strong>{" "}
                    {money(currentTransfer.amount)}
                  </p>
                </div>
              )}

              <button
                className="sw-primary w-full rounded-lg p-3 disabled:opacity-50"
                type="submit"
                disabled={!currentTransfer || loading}
              >
                {loading ? "Processing..." : "Declare repayment"}
              </button>
            </form>
          )}
        </div>

        {/* SETTLEMENT DECISION */}
        <div className="sw-panel p-6">
          <h3 className="text-xl font-bold mb-4">
            Settlement decision
          </h3>

          {!settlement ? (
            <p className="text-(--sw-muted)">
              Declare a repayment to view its details and available actions here.
            </p>
          ) : (
            <div className="space-y-3">

              <p className="text-sm text-(--sw-muted)">
                Settlement ID
              </p>

              {/* Display a shortened ID, but keep the original UUID in state. */}
              <p className="break-all font-medium">
                #{settlement.id.slice(0, 8).toUpperCase()}
              </p>

              <p>
                {memberName(settlement.debtorId)} →{" "}
                {memberName(settlement.creditorId)}
              </p>

              <p className="text-2xl font-bold text-(--sw-forest)">
                {money(settlement.amount)}
              </p>

              <p>
                Status: <strong>{settlement.status}</strong>
              </p>

              {settlement.status === "PENDING" && (
                <div className="flex gap-3 pt-3">

                  <button
                    type="button"
                    onClick={() => void decideSettlement("confirm")}
                    disabled={loading}
                    className="flex-1 bg-emerald-600 text-white rounded-lg p-3 disabled:opacity-50"
                  >
                    Confirm
                  </button>

                  <button
                    type="button"
                    onClick={() => void decideSettlement("reject")}
                    disabled={loading}
                    className="flex-1 bg-red-600 text-white rounded-lg p-3 disabled:opacity-50"
                  >
                    Reject
                  </button>

                </div>
              )}

              {settlement.status === "CONFIRMED" && (
                <p className="text-emerald-700 font-medium">
                  This repayment has been confirmed.
                </p>
              )}

              {settlement.status === "REJECTED" && (
                <p className="text-red-600 font-medium">
                  This repayment has been rejected. The debt remains open.
                </p>
              )}

            </div>
          )}
        </div>
      </section>

      <footer className="text-center text-sm text-(--sw-muted) py-6">
        ShareWise · Student Project
      </footer>

    </main>
  );
}
