package com.sharewise.expenses.domain;

import java.util.Objects;
import java.util.UUID;

/** Typed identifier of an expense. */
public record ExpenseId(String value) {

    public ExpenseId {
        Objects.requireNonNull(value, "ExpenseId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("ExpenseId must not be blank");
        }
    }

    public static ExpenseId newId() {
        return new ExpenseId(UUID.randomUUID().toString());
    }

    public static ExpenseId of(String value) {
        return new ExpenseId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
