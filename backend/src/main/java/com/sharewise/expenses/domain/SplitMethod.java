package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Strategy that turns the total of an expense into one Share per participant.
 * Every implementation guarantees that the shares add up to the total, to the cent.
 */
public sealed interface SplitMethod permits EqualSplit, ExactSplit, PercentageSplit, WeightedSplit {

    SplitType type();

    /** The participants, in the order they were given. */
    Set<MemberId> participants();

    /**
     * The value given for each participant: the exact amount, the percentage or the weight.
     * An equal split has no values, so the map is empty.
     */
    Map<MemberId, BigDecimal> values();

    List<Share> computeShares(Money total);

    /** Builds the right split method from its type, the participants and the value entered for each one. */
    static SplitMethod of(SplitType type, List<MemberId> participants, Map<MemberId, BigDecimal> values) {
        Objects.requireNonNull(type, "split method must not be null");
        return switch (type) {
            case EQUAL -> new EqualSplit(participants);
            case EXACT -> new ExactSplit(values);
            case PERCENTAGE -> new PercentageSplit(values);
            case WEIGHTED -> new WeightedSplit(values);
        };
    }

    // Shared checks used by the implementations.

    static void requireParticipants(Collection<MemberId> participants) {
        if (participants == null || participants.isEmpty()) {
            throw new IllegalArgumentException("An expense needs at least one participant");
        }
        if (participants.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A participant must not be null");
        }
    }

    static Map<MemberId, BigDecimal> requirePositiveValues(Map<MemberId, BigDecimal> values, String label) {
        if (values == null) {
            throw new IllegalArgumentException("An expense needs at least one participant");
        }
        requireParticipants(values.keySet());
        Map<MemberId, BigDecimal> copy = new LinkedHashMap<>();
        values.forEach((member, value) -> {
            if (value == null || value.signum() <= 0) {
                throw new IllegalArgumentException(label + " must be positive for every participant");
            }
            copy.put(member, value);
        });
        return copy;
    }
}
