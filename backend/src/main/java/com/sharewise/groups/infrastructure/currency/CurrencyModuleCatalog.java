package com.sharewise.groups.infrastructure.currency;

import com.sharewise.currency.application.CurrencyService;
import com.sharewise.groups.application.CurrencyCatalog;
import org.springframework.stereotype.Component;

import java.util.Currency;
import java.util.stream.Collectors;

/**
 * Adapter for the CurrencyCatalog port: a group currency must be one of the currencies
 * known by the currency module (the ones that have an exchange rate).
 */
@Component
public class CurrencyModuleCatalog implements CurrencyCatalog {

    private final CurrencyService currencies;

    public CurrencyModuleCatalog(CurrencyService currencies) {
        this.currencies = currencies;
    }

    @Override
    public void requireSupported(Currency currency) {
        if (!currencies.rates().supports(currency)) {
            String supported = currencies.supportedCurrencies().stream()
                    .map(Currency::getCurrencyCode)
                    .collect(Collectors.joining(", "));
            throw new IllegalArgumentException(
                    "Currency " + currency.getCurrencyCode() + " is not supported. Choose one of: " + supported);
        }
    }
}
