package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Each participant gets a percentage of the total. The percentages must add up to 100. */
public final class PercentageSplit implements SplitMethod {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final Map<MemberId, BigDecimal> percentages;

    public PercentageSplit(Map<MemberId, BigDecimal> percentages) {
        Map<MemberId, BigDecimal> checked = SplitMethod.requirePositiveValues(percentages, "The percentage");
        BigDecimal sum = checked.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(HUNDRED) != 0) {
            throw new IllegalArgumentException(
                    "The percentages add up to " + sum.stripTrailingZeros().toPlainString() + " % instead of 100 %");
        }
        this.percentages = Collections.unmodifiableMap(checked);
    }

    @Override
    public SplitType type() {
        return SplitType.PERCENTAGE;
    }

    @Override
    public Set<MemberId> participants() {
        return percentages.keySet();
    }

    @Override
    public Map<MemberId, BigDecimal> values() {
        return percentages;
    }

    @Override
    public List<Share> computeShares(Money total) {
        return Amounts.proportional(total, percentages);
    }
}
