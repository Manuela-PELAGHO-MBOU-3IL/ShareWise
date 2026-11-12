package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Each participant gets an exact amount. The amounts must add up to the total. */
public final class ExactSplit implements SplitMethod {

    private final Map<MemberId, BigDecimal> amounts;

    public ExactSplit(Map<MemberId, BigDecimal> amounts) {
        this.amounts = Collections.unmodifiableMap(SplitMethod.requirePositiveValues(amounts, "The amount"));
    }

    @Override
    public SplitType type() {
        return SplitType.EXACT;
    }

    @Override
    public Set<MemberId> participants() {
        return amounts.keySet();
    }

    @Override
    public Map<MemberId, BigDecimal> values() {
        return amounts;
    }

    @Override
    public List<Share> computeShares(Money total) {
        List<Share> shares = new ArrayList<>();
        Money sum = Money.zero(total.currency());
        for (Map.Entry<MemberId, BigDecimal> entry : amounts.entrySet()) {
            Money amount = Amounts.money(entry.getValue(), total.currency());
            shares.add(new Share(entry.getKey(), amount));
            sum = sum.add(amount);
        }
        if (!sum.equals(total)) {
            throw new IllegalArgumentException(
                    "The exact amounts add up to " + sum + " but the expense is " + total);
        }
        return shares;
    }
}
