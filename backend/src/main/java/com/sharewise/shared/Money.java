package com.sharewise.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * Shared Kernel - un montant d'argent dans une devise, toujours au centime pres.
 * Value Object : immuable, chaque operation renvoie un NOUVEAU Money.
 * Exemple : Money.of("12.50", "EUR") = 12,50 EUR
 */
public record Money(BigDecimal amount, Currency currency) {

    // Gardien : s'execute a CHAQUE creation d'un Money
    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        // 2 decimales obligatoires ; refuse les fractions de centime (ex. 12.345)
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Facon simple de creer un montant : Money.of("90.00", "EUR"). */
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
     * Partage le montant en parts egales SANS perdre de centime.
     * Exemple : 100.00 EUR en 3 parts -> [33.34, 33.33, 33.33]
     */
    public List<Money> allocate(int parts) {
        if (parts <= 0) {
            throw new IllegalArgumentException("parts must be positive");
        }
        BigDecimal cents = amount.movePointRight(2);                       // 100.00 -> 10000 centimes
        BigDecimal[] division = cents.divideAndRemainder(BigDecimal.valueOf(parts));
        BigDecimal base = division[0];                                     // 10000 / 3 = 3333
        int remainder = division[1].intValue();                            // reste : 1 centime
        BigDecimal extra = BigDecimal.valueOf(Integer.signum(remainder));  // +1 (ou -1 si montant negatif)
        int partsWithExtra = Math.abs(remainder);

        List<Money> result = new ArrayList<>();
        for (int i = 0; i < parts; i++) {
            BigDecimal shareCents = (i < partsWithExtra) ? base.add(extra) : base;
            result.add(new Money(shareCents.movePointLeft(2), currency));  // 3334 -> 33.34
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
