"use client";

import { useEffect, useState } from "react";
import {
  convertCurrency,
  fetchRates,
  fetchSupportedCurrencies,
  formatMoney,
  type ConversionResult,
  type CurrencyInfo,
  type RatesResult,
} from "@/lib/currency";

// At most two decimals, like the backend (a negative amount is allowed: balances can be negative).
const AMOUNT_PATTERN = /^-?\d{1,12}(\.\d{1,2})?$/;

const fieldClass = "w-full border rounded-lg px-4 py-3 bg-white";

function formatRate(rate: number): string {
  return rate.toLocaleString("en-GB", { maximumSignificantDigits: 6 });
}

export default function CurrencyPage() {
  const [currencies, setCurrencies] = useState<CurrencyInfo[]>([]);
  const [amount, setAmount] = useState("100.00");
  const [from, setFrom] = useState("EUR");
  const [to, setTo] = useState("USD");
  const [base, setBase] = useState("EUR");

  // Each answer remembers the request it belongs to, so a late answer is never shown for another request.
  const [conversion, setConversion] = useState<{ key: string; data: ConversionResult } | null>(null);
  const [conversionError, setConversionError] = useState<{ key: string; message: string } | null>(null);
  const [rates, setRates] = useState<RatesResult | null>(null);
  const [error, setError] = useState("");

  const amountValid = AMOUNT_PATTERN.test(amount.trim());
  const conversionKey = `${amount.trim()}|${from}|${to}`;

  // The list of currencies the backend can convert.
  useEffect(() => {
    let cancelled = false;
    fetchSupportedCurrencies()
      .then((data) => {
        if (!cancelled) setCurrencies(data);
      })
      .catch((cause: Error) => {
        if (!cancelled) setError(cause.message);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  // The rate table for the chosen base currency.
  useEffect(() => {
    let cancelled = false;
    fetchRates(base)
      .then((data) => {
        if (!cancelled) setRates(data);
      })
      .catch((cause: Error) => {
        if (!cancelled) setError(cause.message);
      });
    return () => {
      cancelled = true;
    };
  }, [base]);

  // The conversion, recomputed whenever the amount or a currency changes.
  useEffect(() => {
    if (!AMOUNT_PATTERN.test(amount.trim())) return;
    const key = `${amount.trim()}|${from}|${to}`;
    let cancelled = false;
    convertCurrency(amount.trim(), from, to)
      .then((data) => {
        if (!cancelled) {
          setConversion({ key, data });
          setConversionError(null);
        }
      })
      .catch((cause: Error) => {
        if (!cancelled) setConversionError({ key, message: cause.message });
      });
    return () => {
      cancelled = true;
    };
  }, [amount, from, to]);

  const shownConversion = conversion?.key === conversionKey ? conversion.data : null;
  const shownConversionError = conversionError?.key === conversionKey ? conversionError.message : "";

  const options = currencies.length > 0 ? currencies : [{ code: "EUR", name: "Euro" }];

  return (
    <main className="sw-dashboard">
      <section className="sw-dashboard-heading">
        <h1>Currency</h1>
        <p className="text-(--sw-muted) mt-1">
          Convert an amount between the currencies your groups use.
        </p>
      </section>

      {error && (
        <div className="bg-red-50 text-red-700 border border-red-200 p-4 rounded-lg">{error}</div>
      )}

      <section className="sw-panel p-6" aria-labelledby="converter-title">
        <h2 id="converter-title" className="text-xl font-bold mb-4">
          Converter
        </h2>

        <div className="grid gap-4 md:grid-cols-[1fr_1fr_auto_1fr] items-end">
          <label className="block">
            <span className="block text-sm font-semibold mb-1">Amount</span>
            <input
              className={fieldClass}
              inputMode="decimal"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              aria-invalid={!amountValid}
            />
          </label>

          <label className="block">
            <span className="block text-sm font-semibold mb-1">From</span>
            <select className={fieldClass} value={from} onChange={(event) => setFrom(event.target.value)}>
              {options.map((currency) => (
                <option key={currency.code} value={currency.code}>
                  {currency.code} · {currency.name}
                </option>
              ))}
            </select>
          </label>

          <button
            type="button"
            className="rounded-lg border px-4 py-3 font-semibold bg-white"
            onClick={() => {
              setFrom(to);
              setTo(from);
            }}
            aria-label="Swap currencies"
            title="Swap currencies"
          >
            ⇄
          </button>

          <label className="block">
            <span className="block text-sm font-semibold mb-1">To</span>
            <select className={fieldClass} value={to} onChange={(event) => setTo(event.target.value)}>
              {options.map((currency) => (
                <option key={currency.code} value={currency.code}>
                  {currency.code} · {currency.name}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="mt-5 rounded-xl bg-(--sw-mint) p-4" aria-live="polite">
          {!amountValid ? (
            <p className="text-(--sw-muted)">Enter an amount with at most two decimals, for example 25.50.</p>
          ) : shownConversionError ? (
            <p className="text-red-700">{shownConversionError}</p>
          ) : shownConversion ? (
            <>
              <p className="text-sm text-(--sw-muted)">
                {formatMoney(shownConversion.amount, shownConversion.from)} =
              </p>
              <p className="text-2xl font-extrabold text-(--sw-forest)">
                {formatMoney(shownConversion.result, shownConversion.to)}
              </p>
              <p className="text-xs text-(--sw-muted) mt-1">
                1 {shownConversion.from} = {formatRate(shownConversion.rate)} {shownConversion.to}
              </p>
            </>
          ) : (
            <p className="text-(--sw-muted)">Converting...</p>
          )}
        </div>
      </section>

      <section className="sw-panel p-6" aria-labelledby="rates-title">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <h2 id="rates-title" className="text-xl font-bold">
            Exchange rates
          </h2>

          <label className="flex items-center gap-2 text-sm font-semibold">
            1 unit of
            <select
              className="border rounded-lg px-3 py-2 bg-white"
              value={base}
              onChange={(event) => setBase(event.target.value)}
            >
              {options.map((currency) => (
                <option key={currency.code} value={currency.code}>
                  {currency.code}
                </option>
              ))}
            </select>
            is worth
          </label>
        </div>

        {!rates || rates.base !== base ? (
          <p className="text-(--sw-muted)">Loading rates...</p>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left">
                <thead>
                  <tr className="text-sm text-(--sw-muted)">
                    <th className="py-2 pr-4">Currency</th>
                    <th className="py-2 text-right">Rate</th>
                  </tr>
                </thead>
                <tbody>
                  {rates.rates
                    .filter((rate) => rate.code !== rates.base)
                    .map((rate) => (
                      <tr key={rate.code} className="border-t">
                        <td className="py-2 pr-4">
                          <strong>{rate.code}</strong> <span className="text-(--sw-muted)">{rate.name}</span>
                        </td>
                        <td className="py-2 text-right tabular-nums">{formatRate(rate.rate)}</td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </section>
    </main>
  );
}
