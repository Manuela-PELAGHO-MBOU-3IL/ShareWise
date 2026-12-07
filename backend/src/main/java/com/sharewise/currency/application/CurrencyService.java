package com.sharewise.currency.application;

import com.sharewise.currency.application.port.out.ExchangeRateProvider;
import com.sharewise.currency.domain.ExchangeRateTable;
import com.sharewise.currency.domain.UnsupportedCurrencyException;
import com.sharewise.shared.Money;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Comparator;
import java.util.List;

/**
 * Public service of the currency module: other modules (and the REST controller) use this class only.
 * It never sees the external API, only the ExchangeRateProvider port.
 */
@Service
public class CurrencyService {

    private final ExchangeRateProvider provider;

    public CurrencyService(ExchangeRateProvider provider) {
        this.provider = provider;
    }

    /** The currencies we can convert, sorted by code. */
    public List<Currency> supportedCurrencies() {
        return provider.latest().currencies().stream()
                .sorted(Comparator.comparing(Currency::getCurrencyCode))
                .toList();
    }

    /** The current rate table (base currency = 1). */
    public ExchangeRateTable rates() {
        return provider.latest();
    }

    /** Parses an ISO 4217 code such as "EUR" (a clear error message instead of a bare IllegalArgumentException). */
    public Currency parseCurrency(String code) {
        if (code == null || code.isBlank()) {
            throw new UnsupportedCurrencyException("Currency code is required");
        }
        try {
            return Currency.getInstance(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new UnsupportedCurrencyException("Unknown currency: " + code);
        }
    }

    public Money convert(Money amount, Currency target) {
        return convertWithRate(amount, target).result();
    }

    /** Converts an amount; the result is rounded to the cent (HALF_EVEN, the usual banking rule). */
    public Conversion convertWithRate(Money amount, Currency target) {
        ExchangeRateTable table = provider.latest();
        BigDecimal rate = table.rate(amount.currency(), target);
        BigDecimal converted = amount.amount().multiply(rate).setScale(2, RoundingMode.HALF_EVEN);
        return new Conversion(amount, new Money(converted, target), rate, table.asOf());
    }

    /** Same as above, from the raw values of an HTTP request. */
    public Conversion convert(BigDecimal amount, String fromCode, String toCode) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount is required");
        }
        BigDecimal exact;
        try {
            exact = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amount must have at most 2 decimals");
        }
        Currency from = parseCurrency(fromCode);
        Currency to = parseCurrency(toCode);
        return convertWithRate(new Money(exact, from), to);
    }
}
