package com.sharewise.currency.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRateTableTest {

    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency GBP = Currency.getInstance("GBP");

    private final ExchangeRateTable table = new ExchangeRateTable(EUR,
            Map.of(USD, new BigDecimal("1.08"), GBP, new BigDecimal("0.85")), Instant.parse("2026-12-01T00:00:00Z"));

    @Test
    void baseCurrencyIsAlwaysWorthOne() {
        assertEquals(0, BigDecimal.ONE.compareTo(table.unitsPerBase().get(EUR)));
        assertEquals(0, BigDecimal.ONE.compareTo(table.rate(EUR, EUR)));
    }

    @Test
    void rateFromBaseIsTheStoredValue() {
        assertEquals(0, new BigDecimal("1.08").compareTo(table.rate(EUR, USD)));
    }

    @Test
    void crossRateGoesThroughTheBase() {
        // 1 GBP = 1.08 / 0.85 USD = 1.2705882353
        assertEquals(new BigDecimal("1.2705882353"), table.rate(GBP, USD));
    }

    @Test
    void unknownCurrencyIsRejected() {
        assertThrows(UnsupportedCurrencyException.class, () -> table.rate(EUR, Currency.getInstance("JPY")));
    }

    @Test
    void nonPositiveRateIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new ExchangeRateTable(EUR, Map.of(USD, BigDecimal.ZERO), Instant.now()));
    }
}
