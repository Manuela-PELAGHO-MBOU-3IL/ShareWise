package com.sharewise.shared;

import java.util.Objects;
import java.util.UUID;

/**
 * Shared Kernel - identifiant type d'un membre (Value Object).
 * Il enveloppe un simple texte (UUID), mais le compilateur empeche
 * de confondre un MemberId avec un GroupId.
 */
public record MemberId(String value) {

    public MemberId {
        Objects.requireNonNull(value, "MemberId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("MemberId must not be blank");
        }
    }

    /** Cree un nouvel identifiant unique. */
    public static MemberId newId() {
        return new MemberId(UUID.randomUUID().toString());
    }

    /** Reconstruit un identifiant existant (ex. lu en base ou recu en JSON). */
    public static MemberId of(String value) {
        return new MemberId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
