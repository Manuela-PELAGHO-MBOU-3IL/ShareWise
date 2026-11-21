"use client";

import { useState } from "react";

export type CardDetails = {
  cardHolder: string;
  cardNumber: string;
  expiry: string;
  cvc: string;
};

type Props = {
  amountLabel: string; // e.g. "€12.50"
  creditorName: string;
  busy: boolean;
  onPay: (card: CardDetails) => void;
  onCancel: () => void;
};

// Card number typed in groups of four: "4242 4242 4242 4242".
function formatNumber(value: string) {
  return value
    .replace(/\D/g, "")
    .slice(0, 19)
    .replace(/(.{4})/g, "$1 ")
    .trim();
}

// Expiry typed as MM/YY: the slash is added automatically.
function formatExpiry(value: string) {
  const digits = value.replace(/\D/g, "").slice(0, 4);
  return digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;
}

// Quick checks to avoid useless requests; the backend validates everything again.
function problemWith(card: CardDetails): string | null {
  if (!card.cardHolder.trim()) return "Enter the name on the card.";
  const digits = card.cardNumber.replace(/\s/g, "");
  if (digits.length < 13) return "Enter the full card number.";
  if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(card.expiry)) return "Expiry date must look like MM/YY.";
  if (!/^\d{3,4}$/.test(card.cvc)) return "Security code must have 3 or 4 digits.";
  return null;
}

export default function CardPaymentForm({ amountLabel, creditorName, busy, onPay, onCancel }: Props) {
  const [card, setCard] = useState<CardDetails>({ cardHolder: "", cardNumber: "", expiry: "", cvc: "" });
  const [problem, setProblem] = useState<string | null>(null);

  function update(field: keyof CardDetails, value: string) {
    setCard((current) => ({ ...current, [field]: value }));
    setProblem(null);
  }

  return (
    <form
      className="mt-4 rounded-xl border bg-(--sw-mint) p-4 space-y-3"
      onSubmit={(e) => {
        e.preventDefault();
        const found = problemWith(card);
        if (found) {
          setProblem(found);
          return;
        }
        onPay(card);
      }}
    >
      <p className="font-semibold">
        Pay {amountLabel} to {creditorName} by bank card
      </p>

      <div className="grid gap-3 sm:grid-cols-2">
        <label className="block text-sm sm:col-span-2">
          Name on the card
          <input
            autoComplete="cc-name"
            value={card.cardHolder}
            onChange={(e) => update("cardHolder", e.target.value)}
            className="mt-1 w-full rounded-lg border bg-white px-3 py-2"
          />
        </label>
        <label className="block text-sm sm:col-span-2">
          Card number
          <input
            autoComplete="cc-number"
            inputMode="numeric"
            placeholder="1234 5678 9012 3456"
            value={card.cardNumber}
            onChange={(e) => update("cardNumber", formatNumber(e.target.value))}
            className="mt-1 w-full rounded-lg border bg-white px-3 py-2 tabular-nums"
          />
        </label>
        <label className="block text-sm">
          Expiry date
          <input
            autoComplete="cc-exp"
            inputMode="numeric"
            placeholder="MM/YY"
            value={card.expiry}
            onChange={(e) => update("expiry", formatExpiry(e.target.value))}
            className="mt-1 w-full rounded-lg border bg-white px-3 py-2 tabular-nums"
          />
        </label>
        <label className="block text-sm">
          Security code
          <input
            autoComplete="cc-csc"
            inputMode="numeric"
            type="password"
            maxLength={4}
            placeholder="123"
            value={card.cvc}
            onChange={(e) => update("cvc", e.target.value.replace(/\D/g, ""))}
            className="mt-1 w-full rounded-lg border bg-white px-3 py-2 tabular-nums"
          />
        </label>
      </div>

      {problem && <p className="text-sm text-red-700">{problem}</p>}

      <p className="text-xs text-(--sw-muted)">
        Demo payment: no real money moves. Card 4242 4242 4242 4242 is accepted, 4000 0000 0000 0002 is declined.
        Card details are never stored.
      </p>

      <div className="flex flex-wrap gap-2">
        <button
          type="submit"
          disabled={busy}
          className="sw-primary rounded-lg px-4 py-2 font-semibold disabled:opacity-50"
        >
          {busy ? "Paying..." : `Pay ${amountLabel}`}
        </button>
        <button
          type="button"
          onClick={onCancel}
          disabled={busy}
          className="rounded-lg px-4 py-2 font-semibold hover:bg-white disabled:opacity-50"
        >
          Cancel
        </button>
      </div>
    </form>
  );
}
