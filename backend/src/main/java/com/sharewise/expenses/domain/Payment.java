package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.util.Objects;

/** What one member paid towards an expense. Always a positive amount. */
public record Payment(MemberId payer, Money amount) {

    public Payment {
        Objects.requireNonNull(payer, "payer must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("A payment must be a positive amount");
        }
    }
}
