package com.sharewise.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * Shared Kernel value object: an amount of money in a given currency, exact to the cent.
 * Immutable: every operation returns a new Money instance.
 */
public record Money(BigDecimal amount, Currency currency) {

    // Runs on every creation: enforces two decimals and rejects fractions of a cent.
    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static Money of(String amount, String currencyCode) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }

    public static Money of(BigDecimal amount, String currencyCode) {
        return new Money(amount, Currency.getInstance(currencyCode));
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money negate() {
        return new Money(amount.negate(), currency);
    }

    public boolean isZero()     { return amount.signum() == 0; }
    public boolean isPositive() { return amount.signum() > 0; }
    public boolean isNegative() { return amount.signum() < 0; }

    /**
     * Splits the amount into equal parts without losing a cent.
     * Example: 100.00 EUR in 3 parts gives [33.34, 33.33, 33.33].
     */
    public List<Money> allocate(int parts) {
        if (parts <= 0) {
            throw new IllegalArgumentException("parts must be positive");
        }
        // Work in whole cents; leftover cents go to the first parts (taken from them if negative).
        BigDecimal cents = amount.movePointRight(2);
        BigDecimal[] division = cents.divideAndRemainder(BigDecimal.valueOf(parts));
        BigDecimal base = division[0];
        int remainder = division[1].intValue();
        BigDecimal extra = BigDecimal.valueOf(Integer.signum(remainder));
        int partsWithExtra = Math.abs(remainder);

        List<Money> result = new ArrayList<>();
        for (int i = 0; i < parts; i++) {
            BigDecimal shareCents = (i < partsWithExtra) ? base.add(extra) : base;
            result.add(new Money(shareCents.movePointLeft(2), currency));
        }
        return result;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Cannot combine " + currency + " and " + other.currency);
        }
    }

    @Override
    public String toString() {
        return amount + " " + currency.getCurrencyCode();
    }
}
