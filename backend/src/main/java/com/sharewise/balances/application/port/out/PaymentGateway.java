package com.sharewise.balances.application.port.out;

import com.sharewise.balances.application.CardPayment;
import com.sharewise.balances.application.PaymentDeclinedException;

import java.math.BigDecimal;

/** Outgoing port: charges a bank card. A real provider (Stripe, Adyen...) would be plugged in as an adapter. */
public interface PaymentGateway {
    /**
     * @param reference unique id of the repayment, usable by the provider as an idempotency key
     * @throws PaymentDeclinedException if the card is refused
     */
    void charge(CardPayment card, BigDecimal amount, String reference);
}
