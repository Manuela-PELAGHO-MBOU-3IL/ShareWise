package com.sharewise.shared;

import java.util.Objects;
import java.util.UUID;

/**
 * Shared Kernel - identifiant type d'un groupe (Value Object).
 * Il enveloppe un simple texte (UUID), mais le compilateur empeche
 * de confondre un MemberId avec un GroupId.
 */
public record GroupId(String value) {

    public GroupId {
        Objects.requireNonNull(value, "GroupId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("GroupId must not be blank");
        }
    }

    /** Cree un nouvel identifiant unique. */
    public static GroupId newId() {
        return new GroupId(UUID.randomUUID().toString());
    }

    /** Reconstruit un identifiant existant (ex. lu en base ou recu en JSON). */
    public static GroupId of(String value) {
        return new GroupId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
