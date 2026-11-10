package com.sharewise.shared;

import java.util.Objects;
import java.util.UUID;

/**
 * Shared Kernel value object: typed identifier of a group.
 * Wraps a plain string (UUID); the compiler prevents mixing up MemberId and GroupId.
 */
public record GroupId(String value) {

    public GroupId {
        Objects.requireNonNull(value, "GroupId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("GroupId must not be blank");
        }
    }

    public static GroupId newId() {
        return new GroupId(UUID.randomUUID().toString());
    }

    public static GroupId of(String value) {
        return new GroupId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
