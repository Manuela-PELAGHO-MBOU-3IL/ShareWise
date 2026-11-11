// Types and browser-side API calls for the expenses module.
// The browser only talks to the Next.js routes in app/api (BFF pattern).
// Amounts travel as strings so no cent is lost; all calculations are done by the backend.

import { ApiError } from "./groups";

export type SplitMethod = "EQUAL" | "EXACT" | "PERCENTAGE" | "WEIGHTED";

export type AmountLine = {
  memberId: string;
  amount: string | number;
};

export type ParticipantLine = {
  memberId: string;
  value: string | number | null;
};

export type Expense = {
  id: string;
  groupId: string;
  description: string;
  amount: number;
  currency: string;
  date: string;
  version: number;
  payments: AmountLine[];
  split: { method: SplitMethod; participants: ParticipantLine[] };
  shares: AmountLine[];
  netAmounts: AmountLine[];
};

export type ExpenseInput = {
  description: string;
  amount: string;
  date: string;
  payments: AmountLine[];
  splitMethod: SplitMethod;
  participants: ParticipantLine[];
};

/** Display only: formats an amount computed by the backend, e.g. "€90.00". */
export function formatMoney(amount: string | number, currency: string) {
  return new Intl.NumberFormat("en-GB", { style: "currency", currency }).format(Number(amount));
}

async function readResponse<T>(response: Response): Promise<T> {
  if (response.status === 204) {
    return undefined as T;
  }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new ApiError(data.error ?? `Request failed (${response.status})`, response.status);
  }
  return data as T;
}

function jsonRequest(method: string, body: unknown): RequestInit {
  return {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  };
}

export async function fetchExpenses(groupId: string): Promise<Expense[]> {
  return readResponse<Expense[]>(await fetch(`/api/groups/${groupId}/expenses`, { cache: "no-store" }));
}

export async function recordExpense(groupId: string, input: ExpenseInput): Promise<Expense> {
  return readResponse<Expense>(await fetch(`/api/groups/${groupId}/expenses`, jsonRequest("POST", input)));
}

export async function correctExpense(expenseId: string, input: ExpenseInput): Promise<Expense> {
  return readResponse<Expense>(await fetch(`/api/expenses/${expenseId}`, jsonRequest("PUT", input)));
}

export async function deleteExpense(expenseId: string): Promise<void> {
  return readResponse<void>(await fetch(`/api/expenses/${expenseId}`, { method: "DELETE" }));
}

export async function previewSplit(
  amount: string,
  currency: string,
  splitMethod: SplitMethod,
  participants: ParticipantLine[],
  signal?: AbortSignal,
): Promise<AmountLine[]> {
  const response = await fetch("/api/expenses/split-preview", {
    ...jsonRequest("POST", { amount, currency, splitMethod, participants }),
    signal,
  });
  return readResponse<AmountLine[]>(response);
}
