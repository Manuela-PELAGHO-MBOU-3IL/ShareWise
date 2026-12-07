package com.sharewise.currency.infrastructure.external;

import com.sharewise.currency.application.ExchangeRateUnavailableException;
import com.sharewise.currency.domain.ExchangeRateTable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The translation layer of the Anti-Corruption Layer: external format in, our domain model out.
 * It protects the domain from the outside world: status strings, "double" numbers, unknown currency
 * codes and nonsense values stop here and never reach the domain.
 */
public final class ExchangeRateTranslator {

    private ExchangeRateTranslator() {
    }

    public static ExchangeRateTable toDomain(ExternalRatesResponse external) {
        if (external == null || !"success".equals(external.result())) {
            throw new ExchangeRateUnavailableException("The exchange-rate source did not return rates");
        }
        Currency base = parse(external.base_code());
        if (base == null) {
            throw new ExchangeRateUnavailableException("Unknown base currency: " + external.base_code());
        }
        Map<Currency, BigDecimal> rates = new LinkedHashMap<>();
        if (external.conversion_rates() != null) {
            external.conversion_rates().forEach((code, value) -> {
                Currency currency = parse(code);
                // Codes we do not know and values that make no sense are ignored, not trusted.
                if (currency != null && value != null && Double.isFinite(value) && value > 0) {
                    rates.put(currency, BigDecimal.valueOf(value));
                }
            });
        }
        if (rates.isEmpty()) {
            throw new ExchangeRateUnavailableException("The exchange-rate source returned no usable rate");
        }
        return new ExchangeRateTable(base, rates, Instant.ofEpochSecond(external.time_last_update_unix()));
    }

    private static Currency parse(String code) {
        if (code == null) {
            return null;
        }
        try {
            return Currency.getInstance(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
