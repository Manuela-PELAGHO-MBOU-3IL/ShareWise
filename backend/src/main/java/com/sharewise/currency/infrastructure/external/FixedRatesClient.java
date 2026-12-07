package com.sharewise.currency.infrastructure.external;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stand-in for the real API: fixed rates, expressed in the third-party format.
 * Values are "units of currency for 1 EUR". They are for demonstration only, not real market rates.
 */
@Component
public class FixedRatesClient implements ExternalRatesClient {

    static final String BASE = "EUR";
    // Rates "as of" a fixed date, so that the demo always gives the same result.
    static final Instant AS_OF = Instant.parse("2026-12-01T00:00:00Z");

    @Override
    public ExternalRatesResponse fetchLatest(String baseCode) {
        if (!BASE.equalsIgnoreCase(baseCode)) {
            return new ExternalRatesResponse("error", baseCode, AS_OF.getEpochSecond(), Map.of());
        }
        Map<String, Double> rates = new LinkedHashMap<>();
        rates.put("EUR", 1.0);
        rates.put("USD", 1.08);
        rates.put("GBP", 0.85);
        rates.put("CHF", 0.95);
        rates.put("CAD", 1.47);
        rates.put("AUD", 1.65);
        rates.put("JPY", 162.0);
        rates.put("CNY", 7.80);
        rates.put("MAD", 10.80);
        rates.put("XOF", 655.957);
        return new ExternalRatesResponse("success", BASE, AS_OF.getEpochSecond(), rates);
    }
}
