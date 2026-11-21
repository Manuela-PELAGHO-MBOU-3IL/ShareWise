package com.sharewise.balances.application;

/** The bank (payment gateway) refused the card payment. Nothing was recorded. */
public class PaymentDeclinedException extends RuntimeException {
    public PaymentDeclinedException(String message) { super(message); }
}
