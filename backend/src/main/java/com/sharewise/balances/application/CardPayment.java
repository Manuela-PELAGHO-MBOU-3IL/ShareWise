package com.sharewise.balances.application;

import java.time.YearMonth;

/**
 * Bank card details typed by the debtor to repay a debt.
 * They only live for the duration of the payment request: they are sent to the payment gateway and never stored or logged.
 */
public record CardPayment(String holder, String number, YearMonth expiry, String cvc) {

    /** Reads and validates what the user typed (spaces in the number are ignored, expiry is "MM/YY" or "MM/YYYY"). */
    public static CardPayment of(String holder, String number, String expiry, String cvc) {
        if (holder == null || holder.isBlank()) throw new IllegalArgumentException("Card holder name is required");
        String digits = number == null ? "" : number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}") || !passesLuhn(digits)) throw new IllegalArgumentException("Card number is not valid");
        YearMonth parsedExpiry = parseExpiry(expiry);
        if (parsedExpiry.isBefore(YearMonth.now())) throw new IllegalArgumentException("Card has expired");
        if (cvc == null || !cvc.trim().matches("\\d{3,4}")) throw new IllegalArgumentException("Security code must have 3 or 4 digits");
        return new CardPayment(holder.trim(), digits, parsedExpiry, cvc.trim());
    }

    private static YearMonth parseExpiry(String expiry) {
        if (expiry == null || !expiry.trim().matches("(0[1-9]|1[0-2])\\s*/\\s*(\\d{2}|\\d{4})")) {
            throw new IllegalArgumentException("Expiry date must look like MM/YY");
        }
        String[] parts = expiry.trim().split("\\s*/\\s*");
        int year = Integer.parseInt(parts[1]);
        return YearMonth.of(year < 100 ? 2000 + year : year, Integer.parseInt(parts[0]));
    }

    // Luhn checksum: catches mistyped card numbers before anything is sent to the gateway.
    static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) { d *= 2; if (d > 9) d -= 9; }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    /** Last four digits, the only part that is safe to show or log. */
    public String last4() { return number.substring(number.length() - 4); }

    // A record prints all its fields by default: make sure the card never ends up in a log.
    @Override public String toString() { return "CardPayment[**** **** **** " + last4() + "]"; }
}
