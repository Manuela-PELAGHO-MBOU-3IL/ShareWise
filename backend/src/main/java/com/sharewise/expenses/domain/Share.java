package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.util.Objects;

/** The part of an expense that one member has to bear. */
public record Share(MemberId member, Money amount) {

    public Share {
        Objects.requireNonNull(member, "member must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
    }
}
