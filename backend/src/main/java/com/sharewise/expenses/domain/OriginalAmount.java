package com.sharewise.expenses.domain;

import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * What the user typed when an expense was entered in another currency than the group's,
 * and the exchange rate that was used to convert it (units of group currency for 1 unit of this currency).
 * It is kept for information only: the balances always use the amounts in the group currency.
 * The rate is frozen when the expense is recorded, so later rate changes never move the balances.
 */
public record OriginalAmount(Money amount, BigDecimal rate) {

    public OriginalAmount {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(rate, "rate must not be null");
        if (rate.signum() <= 0) {
            throw new IllegalArgumentException("The exchange rate must be positive");
        }
    }
}
