"use client";

import { FormEvent, useEffect, useState } from "react";
import type { Group } from "@/lib/groups";
import {
  AmountLine,
  Expense,
  ExpenseInput,
  ParticipantLine,
  SplitMethod,
  correctExpense,
  formatMoney,
  previewSplit,
  recordExpense,
} from "@/lib/expenses";
import { ConversionResult, convertCurrency, fetchSupportedCurrencies, formatRate } from "@/lib/currency";

const METHODS: { value: SplitMethod; label: string; hint: string }[] = [
  { value: "EQUAL", label: "Equally", hint: "Everyone pays the same part." },
  { value: "EXACT", label: "Amounts", hint: "Enter the exact amount of each person." },
  { value: "PERCENTAGE", label: "Percent", hint: "The percentages must add up to 100 %." },
  { value: "WEIGHTED", label: "Weights", hint: "E.g. 2 for a couple, 1 for a single person." },
];

// A positive amount with at most 2 decimals (same rule as the backend).
const AMOUNT_PATTERN = /^\d{1,12}(\.\d{1,2})?$/;

const inputClass =
  "w-full rounded-lg border border-(--sw-line) px-3 py-2.5 focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)";

function today() {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

const text = (value: string | number | null | undefined) => (value === null || value === undefined ? "" : String(value));

type Props = {
  group: Group;
  expense: Expense | null;
  onSaved: (expense: Expense) => void;
  onCancel: () => void;
};

export default function ExpenseForm({ group, expense, onSaved, onCancel }: Props) {
  const members = group.members;
  const editing = expense !== null;

  const [description, setDescription] = useState(expense?.description ?? "");
  // An expense entered in another currency is edited in that currency (what the user typed).
  const [currency, setCurrency] = useState(expense?.original?.currency ?? group.currency);
  const [amount, setAmount] = useState(text(expense?.original?.amount ?? expense?.amount));
  const [supportedCodes, setSupportedCodes] = useState<string[]>([]);
  const [date, setDate] = useState(() => expense?.date ?? today());

  const [severalPayers, setSeveralPayers] = useState((expense?.payments.length ?? 1) > 1);
  const [payer, setPayer] = useState(expense?.payments[0]?.memberId ?? members[0]?.id ?? "");
  const [paid, setPaid] = useState<Record<string, string>>(() =>
    Object.fromEntries((expense?.payments ?? []).map((p) => [p.memberId, text(p.amount)])),
  );

  const [method, setMethod] = useState<SplitMethod>(expense?.split.method ?? "EQUAL");
  const [included, setIncluded] = useState<Record<string, boolean>>(() =>
    expense
      ? Object.fromEntries(expense.split.participants.map((p) => [p.memberId, true]))
      : Object.fromEntries(members.map((m) => [m.id, true])),
  );
  const [values, setValues] = useState<Record<string, string>>(() =>
    Object.fromEntries((expense?.split.participants ?? []).map((p) => [p.memberId, text(p.value)])),
  );

  // Each preview remembers which input it was computed for, so a stale one is never shown.
  const [previewResult, setPreviewResult] = useState<{
    key: string;
    shares: Record<string, string> | null;
    error: string | null;
  } | null>(null);
  // The conversion into the group currency is done by the currency module (backend), never in the browser.
  const [conversionResult, setConversionResult] = useState<{
    key: string;
    data: ConversionResult | null;
    error: string | null;
  } | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  // Another currency than the group's: converted when saved; one payer, no exact amounts.
  const foreign = currency !== group.currency;
  const severalPayersUsed = severalPayers && !foreign;
  const currencyOptions = Array.from(new Set([group.currency, currency, ...supportedCodes]));

  const amountValid = AMOUNT_PATTERN.test(amount.trim()) && Number(amount) > 0;
  const conversionKey = `${amount.trim()}|${currency}`;
  const conversionReady = foreign && amountValid;
  const conversion = conversionReady && conversionResult?.key === conversionKey ? conversionResult : null;
  const converted = conversion?.data ?? null;

  // The amount the shares are computed on: always in the group currency.
  const splitAmount = foreign ? (converted ? converted.result.toFixed(2) : "") : amount;

  const participants: ParticipantLine[] = members
    .filter((m) => included[m.id])
    .map((m) => ({ memberId: m.id, value: method === "EQUAL" ? null : values[m.id] || null }));

  // The shares are always computed by the backend (split-preview endpoint), never in the browser.
  const previewKey = JSON.stringify([splitAmount, method, participants]);
  const previewReady =
    Number(splitAmount) > 0 &&
    participants.length > 0 &&
    (method === "EQUAL" || participants.every((p) => p.value !== null));
  const current = previewReady && previewResult?.key === previewKey ? previewResult : null;
  const preview = current?.shares ?? null;
  const previewError = current?.error ?? null;

  // The currencies the currency module can convert.
  useEffect(() => {
    let cancelled = false;
    fetchSupportedCurrencies()
      .then((list) => {
        if (!cancelled) setSupportedCodes(list.map((c) => c.code));
      })
      .catch(() => {
        // The group currency stays selectable; the form works as before.
      });
    return () => {
      cancelled = true;
    };
  }, []);

  // The amount in the group currency, shown under the amount and used for the preview of the shares.
  useEffect(() => {
    if (!conversionReady) return;
    let cancelled = false;
    const timer = setTimeout(() => {
      convertCurrency(amount.trim(), currency, group.currency)
        .then((data) => {
          if (!cancelled) setConversionResult({ key: conversionKey, data, error: null });
        })
        .catch((e: Error) => {
          if (!cancelled) setConversionResult({ key: conversionKey, data: null, error: e.message });
        });
    }, 300);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [amount, currency, conversionKey, conversionReady, group.currency]);

  useEffect(() => {
    if (!previewReady) return;
    const controller = new AbortController();
    const timer = setTimeout(() => {
      previewSplit(splitAmount, group.currency, method, participants, controller.signal)
        .then((shares) =>
          setPreviewResult({
            key: previewKey,
            shares: Object.fromEntries(shares.map((s) => [s.memberId, text(s.amount)])),
            error: null,
          }),
        )
        .catch((e: Error) => {
          if (e.name === "AbortError") return;
          setPreviewResult({ key: previewKey, shares: null, error: e.message });
        });
    }, 300);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
    // participants is rebuilt on every render; previewKey captures its content.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [previewKey, previewReady, group.currency]);

  function changeCurrency(next: string) {
    setCurrency(next);
    // Exact amounts are only possible in the group currency.
    if (next !== group.currency && method === "EXACT") {
      changeMethod("EQUAL");
    }
  }

  function changeMethod(next: SplitMethod) {
    setMethod(next);
    // Weights start at 1 part each; other values are entered by the user.
    setValues(next === "WEIGHTED" ? Object.fromEntries(members.map((m) => [m.id, "1"])) : {});
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setFormError(null);

    const payments: AmountLine[] = severalPayersUsed
      ? members.filter((m) => paid[m.id]?.trim()).map((m) => ({ memberId: m.id, amount: paid[m.id].trim() }))
      : [{ memberId: payer, amount: amount.trim() }];

    const input: ExpenseInput = {
      description,
      amount: amount.trim(),
      currency,
      date,
      payments,
      splitMethod: method,
      participants,
    };

    try {
      const saved = expense ? await correctExpense(expense.id, input) : await recordExpense(group.id, input);
      if (!editing) {
        setDescription("");
        setAmount("");
        setPaid({});
      }
      onSaved(saved);
    } catch (e) {
      setFormError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  }

  const methodInfo = METHODS.find((m) => m.value === method)!;
  const valueSuffix = method === "EXACT" ? group.currency : method === "PERCENTAGE" ? "%" : method === "WEIGHTED" ? "parts" : "";

  return (
    <form onSubmit={handleSubmit} className="rounded-2xl border border-(--sw-line) bg-white p-6">
      <h2 className="sw-display text-xl font-bold">{editing ? "Edit the expense" : "New expense"}</h2>
      <p className="mt-1 text-sm text-(--sw-muted)">
        {editing ? "The balances are updated with the new amounts." : "Who paid, and for whom?"}
      </p>

      <label htmlFor="expense-description" className="mt-5 block text-sm font-medium">
        Description
      </label>
      <input
        id="expense-description"
        className={`mt-1.5 ${inputClass}`}
        placeholder="Dinner at Luigi's"
        value={description}
        onChange={(e) => setDescription(e.target.value)}
        maxLength={100}
        required
      />

      <div className="mt-4 grid grid-cols-[1fr_auto] gap-3">
        <div>
          <label htmlFor="expense-amount" className="block text-sm font-medium">
            Amount
          </label>
          <input
            id="expense-amount"
            className={`mt-1.5 tabular-nums ${inputClass}`}
            placeholder="90.00"
            inputMode="decimal"
            pattern="[0-9]+([.][0-9]{1,2})?"
            title="A positive amount with at most 2 decimals, e.g. 12.50"
            value={amount}
            onChange={(e) => setAmount(e.target.value.replace(",", "."))}
            required
          />
        </div>
        <div>
          <label htmlFor="expense-currency" className="block text-sm font-medium">
            Currency
          </label>
          <select
            id="expense-currency"
            className={`mt-1.5 bg-white ${inputClass}`}
            value={currency}
            onChange={(e) => changeCurrency(e.target.value)}
          >
            {currencyOptions.map((code) => (
              <option key={code} value={code}>
                {code}
              </option>
            ))}
          </select>
        </div>
      </div>

      {foreign && (
        <p className="mt-2 text-xs text-(--sw-muted)" aria-live="polite">
          {conversion?.error ? (
            <span className="text-(--sw-danger)">{conversion.error}</span>
          ) : converted ? (
            <>
              ={" "}
              <strong className="text-(--sw-forest)">{formatMoney(converted.result, group.currency)}</strong> · 1{" "}
              {currency} = {formatRate(converted.rate)} {group.currency}.
            </>
          ) : amountValid ? (
            "Converting..."
          ) : (
            `Enter an amount to see it in ${group.currency}.`
          )}{" "}
          The expense is recorded in {group.currency}
          {editing ? ", converted again at the current rate" : ""}. One payer, no exact amounts.
        </p>
      )}

      <label htmlFor="expense-date" className="mt-4 block text-sm font-medium">
        Date
      </label>
      <input
        id="expense-date"
        type="date"
        className={`mt-1.5 ${inputClass}`}
        value={date}
        onChange={(e) => setDate(e.target.value)}
        required
      />

      <fieldset className="mt-5">
        <div className="flex items-center justify-between">
          <legend className="text-sm font-medium">Paid by</legend>
          <label className="flex items-center gap-2 text-sm text-(--sw-muted)">
            <input
              type="checkbox"
              checked={severalPayersUsed}
              disabled={foreign}
              onChange={(e) => setSeveralPayers(e.target.checked)}
              className="accent-(--sw-forest)"
            />
            Several payers
          </label>
        </div>
        {severalPayersUsed ? (
          <ul className="mt-2 space-y-2">
            {members.map((m) => (
              <li key={m.id} className="grid grid-cols-[1fr_8rem] items-center gap-3">
                <label htmlFor={`paid-${m.id}`} className="truncate text-sm">
                  {m.displayName}
                </label>
                <input
                  id={`paid-${m.id}`}
                  className="w-full rounded-lg border border-(--sw-line) px-3 py-2.5 text-right tabular-nums focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)"
                  placeholder="0.00"
                  inputMode="decimal"
                  value={paid[m.id] ?? ""}
                  onChange={(e) => setPaid({ ...paid, [m.id]: e.target.value.replace(",", ".") })}
                />
              </li>
            ))}
          </ul>
        ) : (
          <select
            aria-label="Paid by"
            className={`mt-1.5 bg-white ${inputClass}`}
            value={payer}
            onChange={(e) => setPayer(e.target.value)}
          >
            {members.map((m) => (
              <option key={m.id} value={m.id}>
                {m.displayName}
              </option>
            ))}
          </select>
        )}
      </fieldset>

      <fieldset className="mt-5">
        <legend className="text-sm font-medium">Split</legend>
        <div role="radiogroup" className="mt-1.5 grid grid-cols-4 gap-1 rounded-lg bg-(--sw-mint) p-1">
          {METHODS.map((m) => (
            <button
              key={m.value}
              type="button"
              role="radio"
              aria-checked={method === m.value}
              onClick={() => changeMethod(m.value)}
              disabled={m.value === "EXACT" && foreign}
              className={`rounded-md px-1 py-1.5 text-xs font-bold focus-visible:outline-2 focus-visible:outline-(--sw-forest) disabled:cursor-not-allowed disabled:opacity-40 ${
                method === m.value ? "bg-white text-(--sw-forest) shadow-sm" : "text-(--sw-muted) hover:text-(--sw-forest)"
              }`}
            >
              {m.label}
            </button>
          ))}
        </div>
        <p className="mt-1.5 text-xs text-(--sw-muted)">{methodInfo.hint}</p>

        <ul className="mt-3 divide-y divide-(--sw-line) rounded-lg border border-(--sw-line)">
          {members.map((m) => (
            <li key={m.id} className="flex items-center gap-3 px-3 py-2">
              <label className="flex flex-1 items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  checked={!!included[m.id]}
                  onChange={(e) => setIncluded({ ...included, [m.id]: e.target.checked })}
                  className="accent-(--sw-forest)"
                />
                {m.displayName}
              </label>
              {method !== "EQUAL" && included[m.id] && (
                <span className="flex items-center gap-1">
                  <input
                    aria-label={`${methodInfo.label} for ${m.displayName}`}
                    className="w-20 rounded-md border border-(--sw-line) px-2 py-1 text-right text-sm tabular-nums focus:border-(--sw-forest) focus:outline-2 focus:outline-(--sw-forest)"
                    inputMode="decimal"
                    value={values[m.id] ?? ""}
                    onChange={(e) => setValues({ ...values, [m.id]: e.target.value.replace(",", ".") })}
                  />
                  <span className="w-9 text-xs text-(--sw-muted)">{valueSuffix}</span>
                </span>
              )}
              <span className="w-20 text-right text-sm font-semibold tabular-nums text-(--sw-forest)">
                {included[m.id] && preview?.[m.id] ? formatMoney(preview[m.id], group.currency) : ""}
              </span>
            </li>
          ))}
        </ul>
        {previewError ? (
          <p className="mt-2 text-xs text-(--sw-danger)">{previewError}</p>
        ) : (
          <p className="mt-2 text-xs text-(--sw-muted)">Shares on the right are computed by the server.</p>
        )}
      </fieldset>

      {formError && (
        <p role="alert" className="mt-4 rounded-lg bg-(--sw-danger-soft) px-3 py-2 text-sm text-(--sw-danger)">
          {formError}
        </p>
      )}

      <button
        type="submit"
        disabled={submitting}
        className="mt-5 w-full rounded-lg bg-(--sw-forest) py-2.5 font-bold text-white hover:bg-(--sw-forest-strong) focus-visible:outline-3 focus-visible:outline-(--sw-sun) disabled:opacity-60"
      >
        {submitting ? "Saving..." : editing ? "Save changes" : "Record expense"}
      </button>
      {editing && (
        <button
          type="button"
          onClick={onCancel}
          className="mt-2 w-full rounded-lg py-2 font-semibold text-(--sw-forest) hover:bg-(--sw-mint) focus-visible:outline-2 focus-visible:outline-(--sw-forest)"
        >
          Cancel
        </button>
      )}
    </form>
  );
}
