package com.sharewise.expenses.application.port.out;

import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Output port: what the expenses module needs from the currency module.
 * Implemented in infrastructure/currency, so the expenses module never uses the currency module directly.
 */
public interface CurrencyConversion {

    /**
     * Converts an amount into the target currency (rounded to the cent).
     * Throws an IllegalArgumentException if the currency is not supported, and
     * the currency module's ExchangeRateUnavailableException (HTTP 503) if the rates cannot be read.
     */
    Converted convert(Money amount, Currency target);

    /** The converted amount and the rate that was used: units of target currency for 1 unit of the source. */
    record Converted(Money result, BigDecimal rate) {
    }
}
