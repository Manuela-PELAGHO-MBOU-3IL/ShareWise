package com.sharewise.currency.infrastructure.external;

/**
 * Talks to the third-party API. Today the only implementation returns fixed rates (FixedRatesClient).
 * A real HTTP client can replace it later without touching the domain or the application layer.
 */
public interface ExternalRatesClient {

    ExternalRatesResponse fetchLatest(String baseCode);
}
