package com.sharewise.currency.infrastructure.external;

import java.util.Map;

/**
 * The answer of the third-party exchange-rate API, exactly in ITS format (field names, types, status string).
 * This shape is modelled on the public "exchangerate-api.com v6" JSON. It must never leave the
 * infrastructure package: ExchangeRateTranslator turns it into our own ExchangeRateTable.
 */
public record ExternalRatesResponse(
        String result,                         // "success" or "error"
        String base_code,                      // e.g. "EUR"
        long time_last_update_unix,            // seconds since 1970
        Map<String, Double> conversion_rates   // e.g. {"USD": 1.08, "GBP": 0.85, ...}
) {
}
