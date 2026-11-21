package com.sharewise.balances.infrastructure.payment;

import com.sharewise.balances.application.CardPayment;
import com.sharewise.balances.application.PaymentDeclinedException;
import com.sharewise.balances.application.port.out.PaymentGateway;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Payment gateway used for the student project: no money moves and no card data leaves the application.
 * Every valid card is accepted, except the usual "always declined" test number 4000 0000 0000 0002,
 * which lets the declined-payment path be tried. Replace this adapter to use a real payment provider.
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {
    static final String DECLINED_TEST_CARD = "4000000000000002";

    @Override
    public void charge(CardPayment card, BigDecimal amount, String reference) {
        if (DECLINED_TEST_CARD.equals(card.number())) {
            throw new PaymentDeclinedException("The card was declined by the bank");
        }
    }
}
