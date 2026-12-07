"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { ApiError, Group, fetchGroup } from "@/lib/groups";
import { Expense, deleteExpense, fetchExpenses, formatMoney } from "@/lib/expenses";
import { formatRate } from "@/lib/currency";
import { Avatar } from "../../_components/Avatar";
import ExpenseForm from "./ExpenseForm";

const METHOD_LABELS: Record<string, string> = {
  EQUAL: "Split equally",
  EXACT: "Exact amounts",
  PERCENTAGE: "By percentage",
  WEIGHTED: "By weight",
};

function formatDate(date: string) {
  return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", year: "numeric" }).format(
    new Date(`${date}T00:00:00`),
  );
}

export default function ExpensesView() {
  const { groupId } = useParams<{ groupId: string }>();

  const [group, setGroup] = useState<Group | null>(null);
  const [expenses, setExpenses] = useState<Expense[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [notFound, setNotFound] = useState(false);

  const [editing, setEditing] = useState<Expense | null>(null);
  const [lastChangedId, setLastChangedId] = useState<string | null>(null);
  const [openId, setOpenId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [listError, setListError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([fetchGroup(groupId), fetchExpenses(groupId)])
      .then(([loadedGroup, loadedExpenses]) => {
        setGroup(loadedGroup);
        setExpenses(loadedExpenses);
      })
      .catch((e: Error) => {
        if (e instanceof ApiError && e.status === 404) {
          setNotFound(true);
        } else {
          setLoadError(e.message);
        }
      });
  }, [groupId]);

  const memberName = (memberId: string) =>
    group?.members.find((m) => m.id === memberId)?.displayName ?? "Former member";
  const memberIndex = (memberId: string) => Math.max(0, group?.members.findIndex((m) => m.id === memberId) ?? 0);

  async function reload(changedId: string | null) {
    setExpenses(await fetchExpenses(groupId));
    setLastChangedId(changedId);
  }

  async function handleSaved(expense: Expense) {
    setEditing(null);
    setListError(null);
    await reload(expense.id);
  }

  async function handleDelete(expense: Expense) {
    setBusyId(expense.id);
    setListError(null);
    try {
      await deleteExpense(expense.id);
      if (editing?.id === expense.id) setEditing(null);
      await reload(null);
    } catch (e) {
      setListError((e as Error).message);
    } finally {
      setBusyId(null);
      setConfirmDeleteId(null);
    }
  }

  return (
    <main className="mx-auto max-w-5xl px-6 py-10">
      <Link
        href={`/groups/${groupId}`}
        className="inline-flex items-center gap-1 rounded text-sm font-semibold text-(--sw-forest) hover:underline focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
      >
        <svg width="14" height="14" viewBox="0 0 16 16" aria-hidden="true">
          <path d="M10 3L5 8l5 5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
        Back to the group
      </Link>

      {!group && !loadError && !notFound && <p className="mt-10 text-(--sw-muted)">Loading expenses...</p>}

      {notFound && (
        <div className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-14 text-center">
          <p className="sw-display text-2xl font-bold">Group not found</p>
          <p className="mx-auto mt-2 max-w-md text-(--sw-muted)">This group does not exist or has been deleted.</p>
          <Link
            href="/groups"
            className="mt-6 inline-block rounded-lg bg-(--sw-forest) px-5 py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun)"
          >
            Back to groups
          </Link>
        </div>
      )}

      {loadError && (
        <div role="alert" className="mt-10 rounded-2xl border border-(--sw-line) bg-white px-6 py-12 text-center">
          <p className="sw-display text-xl font-bold">Could not load the expenses</p>
          <p className="mt-1 text-(--sw-muted)">{loadError}</p>
        </div>
      )}

      {group && expenses && (
        <>
          <header className="mt-6 flex flex-wrap items-end justify-between gap-6 border-b border-(--sw-line) pb-8">
            <div>
              <p className="text-sm font-semibold uppercase tracking-wider text-(--sw-muted)">{group.name}</p>
              <h1 className="sw-display mt-1 text-5xl font-extrabold">Expenses</h1>
            </div>
            <dl className="flex gap-8 text-sm">
              <div>
                <dt className="text-(--sw-muted)">Expenses</dt>
                <dd className="sw-display text-2xl font-bold">{expenses.length}</dd>
              </div>
              <div>
                <dt className="text-(--sw-muted)">Currency</dt>
                <dd className="sw-display text-2xl font-bold">{group.currency}</dd>
              </div>
            </dl>
          </header>

          <div className="mt-8 grid gap-10 lg:grid-cols-[1fr_380px]">
            <section aria-labelledby="expenses-title" className="min-w-0">
              <h2 id="expenses-title" className="sw-display text-2xl font-bold">
                History
              </h2>

              {expenses.length === 0 ? (
                <div className="mt-4 rounded-2xl border border-dashed border-(--sw-line) bg-white px-6 py-12 text-center">
                  <p className="sw-display text-lg font-bold">No expenses yet</p>
                  <p className="mt-1 text-sm text-(--sw-muted)">Record the first one with the form.</p>
                </div>
              ) : (
                <ul className="mt-4 space-y-3">
                  {expenses.map((expense) => {
                    const open = openId === expense.id;
                    const busy = busyId === expense.id;
                    const payers = expense.payments.map((p) => memberName(p.memberId)).join(", ");
                    return (
                      <li
                        key={expense.id}
                        className={`rounded-2xl border bg-white ${editing?.id === expense.id ? "border-(--sw-forest)" : "border-(--sw-line)"} ${expense.id === lastChangedId ? "sw-arrive" : ""}`}
                      >
                        <div className="flex flex-wrap items-start gap-x-4 gap-y-2 px-5 py-4">
                          <div className="min-w-0 flex-1">
                            <p className="truncate font-bold">{expense.description}</p>
                            <p className="mt-0.5 text-sm text-(--sw-muted)">
                              {formatDate(expense.date)} · Paid by {payers} · {METHOD_LABELS[expense.split.method]}
                            </p>
                          </div>
                          <div className="text-right">
                            <p className="sw-display text-xl font-bold tabular-nums">
                              {formatMoney(expense.amount, expense.currency)}
                            </p>
                            {expense.original && (
                              <p className="text-xs tabular-nums text-(--sw-muted)">
                                {formatMoney(expense.original.amount, expense.original.currency)} · 1{" "}
                                {expense.original.currency} = {formatRate(expense.original.rate)} {expense.currency}
                              </p>
                            )}
                          </div>
                        </div>

                        {open && (
                          <div className="overflow-x-auto border-t border-(--sw-line) px-5 py-3">
                            <table className="w-full text-sm">
                              <thead>
                                <tr className="text-left text-(--sw-muted)">
                                  <th className="py-1 font-medium">Member</th>
                                  <th className="py-1 pl-3 text-right font-medium">Paid</th>
                                  <th className="py-1 pl-3 text-right font-medium">Share</th>
                                  <th className="py-1 pl-3 text-right font-medium">Net</th>
                                </tr>
                              </thead>
                              <tbody>
                                {expense.netAmounts.map((line) => {
                                  const paid = expense.payments.find((p) => p.memberId === line.memberId);
                                  const share = expense.shares.find((s) => s.memberId === line.memberId);
                                  const net = Number(line.amount);
                                  return (
                                    <tr key={line.memberId} className="border-t border-(--sw-line)/60">
                                      <td className="py-1.5">
                                        <span className="flex items-center gap-2">
                                          <span className="hidden sm:inline-flex">
                                            <Avatar name={memberName(line.memberId)} index={memberIndex(line.memberId)} />
                                          </span>
                                          {memberName(line.memberId)}
                                        </span>
                                      </td>
                                      <td className="whitespace-nowrap py-1.5 pl-3 text-right tabular-nums text-(--sw-muted)">
                                        {paid ? formatMoney(paid.amount, expense.currency) : "—"}
                                      </td>
                                      <td className="whitespace-nowrap py-1.5 pl-3 text-right tabular-nums text-(--sw-muted)">
                                        {share ? formatMoney(share.amount, expense.currency) : "—"}
                                      </td>
                                      <td
                                        className={`whitespace-nowrap py-1.5 pl-3 text-right font-semibold tabular-nums ${net > 0 ? "text-[#1f7a50]" : net < 0 ? "text-(--sw-danger)" : ""}`}
                                      >
                                        {net > 0 ? "+" : ""}
                                        {formatMoney(line.amount, expense.currency)}
                                      </td>
                                    </tr>
                                  );
                                })}
                              </tbody>
                            </table>
                          </div>
                        )}

                        <div className="flex flex-wrap items-center gap-1 border-t border-(--sw-line) px-3 py-2 text-sm">
                          <button
                            type="button"
                            onClick={() => setOpenId(open ? null : expense.id)}
                            aria-expanded={open}
                            className="rounded-md px-3 py-1 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
                          >
                            {open ? "Hide details" : "Who owes what"}
                          </button>
                          <span className="flex-1" />
                          {confirmDeleteId === expense.id ? (
                            <>
                              <span className="text-(--sw-muted)">Delete this expense?</span>
                              <button
                                type="button"
                                onClick={() => handleDelete(expense)}
                                disabled={busy}
                                className="rounded-md bg-(--sw-danger) px-3 py-1 font-semibold text-white hover:brightness-110 focus-visible:outline-2 focus-visible:outline-(--sw-danger) disabled:opacity-60"
                              >
                                {busy ? "Deleting..." : "Delete"}
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteId(null)}
                                className="rounded-md px-3 py-1 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
                              >
                                Cancel
                              </button>
                            </>
                          ) : (
                            <>
                              <button
                                type="button"
                                onClick={() => setEditing(expense)}
                                className="rounded-md px-3 py-1 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
                              >
                                Edit
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setListError(null);
                                  setConfirmDeleteId(expense.id);
                                }}
                                className="rounded-md px-3 py-1 font-semibold text-(--sw-danger) hover:bg-(--sw-danger-soft) focus-visible:outline-2 focus-visible:outline-(--sw-danger)"
                              >
                                Delete
                              </button>
                            </>
                          )}
                        </div>
                      </li>
                    );
                  })}
                </ul>
              )}

              {listError && (
                <p role="alert" className="mt-3 rounded-lg bg-(--sw-danger-soft) px-4 py-2.5 text-sm text-(--sw-danger)">
                  {listError}
                </p>
              )}
            </section>

            <aside className="lg:self-start">
              <ExpenseForm
                key={editing ? `${editing.id}-${editing.version}` : "new"}
                group={group}
                expense={editing}
                onSaved={handleSaved}
                onCancel={() => setEditing(null)}
              />
            </aside>
          </div>
        </>
      )}
    </main>
  );
}
