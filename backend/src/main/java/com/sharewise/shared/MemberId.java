package com.sharewise.shared;

import java.util.Objects;
import java.util.UUID;

/**
 * Shared Kernel value object: typed identifier of a group member.
 * Wraps a plain string (UUID); the compiler prevents mixing up MemberId and GroupId.
 */
public record MemberId(String value) {

    public MemberId {
        Objects.requireNonNull(value, "MemberId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("MemberId must not be blank");
        }
    }

    public static MemberId newId() {
        return new MemberId(UUID.randomUUID().toString());
    }

    public static MemberId of(String value) {
        return new MemberId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
