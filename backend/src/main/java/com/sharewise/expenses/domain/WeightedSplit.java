package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Each participant gets a number of parts: with weights 2 and 1,
 * the first participant pays two thirds and the second one third.
 */
public final class WeightedSplit implements SplitMethod {

    private final Map<MemberId, BigDecimal> weights;

    public WeightedSplit(Map<MemberId, BigDecimal> weights) {
        this.weights = Collections.unmodifiableMap(SplitMethod.requirePositiveValues(weights, "The weight"));
    }

    @Override
    public SplitType type() {
        return SplitType.WEIGHTED;
    }

    @Override
    public Set<MemberId> participants() {
        return weights.keySet();
    }

    @Override
    public Map<MemberId, BigDecimal> values() {
        return weights;
    }

    @Override
    public List<Share> computeShares(Money total) {
        return Amounts.proportional(total, weights);
    }
}
