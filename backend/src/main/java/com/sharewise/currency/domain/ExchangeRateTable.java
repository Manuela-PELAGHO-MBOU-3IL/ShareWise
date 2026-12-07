package com.sharewise.currency.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Collections;
import java.util.Currency;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Our own model of exchange rates (the "clean" side of the Anti-Corruption Layer).
 * unitsPerBase: how many units of each currency are worth 1 unit of the base currency.
 * Any pair (from, to) can then be computed through the base: rate = to / from.
 */
public record ExchangeRateTable(Currency base, Map<Currency, BigDecimal> unitsPerBase, Instant asOf) {

    private static final int RATE_SCALE = 10;

    public ExchangeRateTable {
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(unitsPerBase, "unitsPerBase must not be null");
        Objects.requireNonNull(asOf, "asOf must not be null");
        Map<Currency, BigDecimal> copy = new LinkedHashMap<>();
        copy.put(base, BigDecimal.ONE);
        unitsPerBase.forEach((currency, rate) -> {
            if (rate == null || rate.signum() <= 0) {
                throw new IllegalArgumentException("Exchange rate for " + currency + " must be positive");
            }
            if (!currency.equals(base)) {
                copy.put(currency, rate);
            }
        });
        unitsPerBase = Map.copyOf(copy);
    }

    /** All currencies we can convert from / to, in alphabetical order of their code. */
    public Set<Currency> currencies() {
        TreeMap<String, Currency> sorted = new TreeMap<>();
        unitsPerBase.keySet().forEach(c -> sorted.put(c.getCurrencyCode(), c));
        return Collections.unmodifiableSet(new LinkedHashSet<>(sorted.values()));
    }

    public boolean supports(Currency currency) {
        return unitsPerBase.containsKey(currency);
    }

    /** How many units of "to" you get for 1 unit of "from". */
    public BigDecimal rate(Currency from, Currency to) {
        requireSupported(from);
        requireSupported(to);
        if (from.equals(to)) {
            return BigDecimal.ONE.setScale(RATE_SCALE);
        }
        return unitsPerBase.get(to).divide(unitsPerBase.get(from), RATE_SCALE, RoundingMode.HALF_EVEN);
    }

    private void requireSupported(Currency currency) {
        if (!supports(currency)) {
            throw new UnsupportedCurrencyException("No exchange rate available for " + currency.getCurrencyCode());
        }
    }
}
