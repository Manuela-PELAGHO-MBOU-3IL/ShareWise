// Types and browser-side API calls for the currency module (backend: /currency/...).
import { apiGet } from "./api";

export type CurrencyInfo = { code: string; name: string };

export type Rate = { code: string; name: string; rate: number };

export type RatesResult = { base: string; asOf: string; rates: Rate[] };

export type ConversionResult = {
  amount: number;
  from: string;
  to: string;
  rate: number;
  result: number;
  asOf: string;
};

export function fetchSupportedCurrencies(): Promise<CurrencyInfo[]> {
  return apiGet<CurrencyInfo[]>("/currency/supported");
}

export function fetchRates(base: string): Promise<RatesResult> {
  return apiGet<RatesResult>("/currency/rates", { base });
}

export function convertCurrency(amount: string, from: string, to: string): Promise<ConversionResult> {
  return apiGet<ConversionResult>("/currency/convert", { amount, from, to });
}

// Formats an exchange rate with at most 6 significant digits, e.g. "0.925926".
export function formatRate(rate: number): string {
  return rate.toLocaleString("en-GB", { maximumSignificantDigits: 6 });
}

// Formats an amount in a currency (falls back to "12.50 XXX" if the browser does not know the code).
export function formatMoney(value: number, currency: string): string {
  try {
    return new Intl.NumberFormat("en-GB", { style: "currency", currency }).format(value);
  } catch {
    return `${value.toFixed(2)} ${currency}`;
  }
}
