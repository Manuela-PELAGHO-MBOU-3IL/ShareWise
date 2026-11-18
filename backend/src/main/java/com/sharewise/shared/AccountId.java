package com.sharewise.shared;

import java.util.Objects;
import java.util.UUID;

/**
 * Shared Kernel value object: typed identifier of a user account (identity module).
 * Other modules keep only this id, never the account itself.
 */
public record AccountId(String value) {

    public AccountId {
        Objects.requireNonNull(value, "AccountId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("AccountId must not be blank");
        }
    }

    public static AccountId newId() {
        return new AccountId(UUID.randomUUID().toString());
    }

    public static AccountId of(String value) {
        return new AccountId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
