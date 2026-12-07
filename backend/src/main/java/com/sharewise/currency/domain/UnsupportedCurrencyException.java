package com.sharewise.currency.domain;

/** The currency is unknown or has no exchange rate. Mapped to HTTP 400 (it is an IllegalArgumentException). */
public class UnsupportedCurrencyException extends IllegalArgumentException {
    public UnsupportedCurrencyException(String message) {
        super(message);
    }
}
