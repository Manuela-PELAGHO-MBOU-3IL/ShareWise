package com.sharewise.currency.infrastructure;

import com.sharewise.currency.application.ExchangeRateUnavailableException;
import com.sharewise.currency.application.port.out.ExchangeRateProvider;
import com.sharewise.currency.domain.ExchangeRateTable;
import com.sharewise.currency.infrastructure.external.ExchangeRateTranslator;
import com.sharewise.currency.infrastructure.external.ExternalRatesClient;
import org.springframework.stereotype.Component;

/** Adapter of the ExchangeRateProvider port: calls the external client, then translates its answer. */
@Component
public class AclExchangeRateProvider implements ExchangeRateProvider {

    private static final String BASE_CURRENCY = "EUR";

    private final ExternalRatesClient client;

    public AclExchangeRateProvider(ExternalRatesClient client) {
        this.client = client;
    }

    @Override
    public ExchangeRateTable latest() {
        try {
            return ExchangeRateTranslator.toDomain(client.fetchLatest(BASE_CURRENCY));
        } catch (ExchangeRateUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ExchangeRateUnavailableException("Exchange rates are temporarily unavailable", e);
        }
    }
}
