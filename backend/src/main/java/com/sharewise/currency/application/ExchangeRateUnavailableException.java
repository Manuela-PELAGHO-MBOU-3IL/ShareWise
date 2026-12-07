package com.sharewise.currency.application;

/** The exchange-rate source did not answer, or answered something we cannot use. Mapped to HTTP 503. */
public class ExchangeRateUnavailableException extends RuntimeException {
    public ExchangeRateUnavailableException(String message) {
        super(message);
    }

    public ExchangeRateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
