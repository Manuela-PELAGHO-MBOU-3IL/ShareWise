package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Money helpers of the expenses module. */
public final class Amounts {

    private Amounts() {
    }

    /** Builds a Money, with a clear error message when the amount has more than 2 decimals. */
    public static Money money(BigDecimal amount, Currency currency) {
        if (amount == null) {
            throw new IllegalArgumentException("An amount is required");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("An amount cannot have more than 2 decimals: " + amount.toPlainString());
        }
        return new Money(amount, currency);
    }

    /**
     * Splits the total in proportion to the given weights, without losing a cent.
     * Every participant first gets the rounded-down number of cents; the cents left over
     * go one by one to the participants with the largest remainder (largest remainder method).
     */
    static List<Share> proportional(Money total, Map<MemberId, BigDecimal> weights) {
        List<MemberId> members = new ArrayList<>(weights.keySet());
        BigDecimal weightSum = weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCents = total.amount().movePointRight(2);

        int n = members.size();
        BigDecimal[] cents = new BigDecimal[n];
        BigDecimal[] remainders = new BigDecimal[n];
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < n; i++) {
            BigDecimal numerator = totalCents.multiply(weights.get(members.get(i)));
            BigDecimal[] division = numerator.divideAndRemainder(weightSum);
            cents[i] = division[0];
            remainders[i] = division[1];
            allocated = allocated.add(division[0]);
        }

        int leftover = totalCents.subtract(allocated).intValueExact();
        // Largest remainder first; on a tie, the participant given first wins.
        List<Integer> order = IntStream.range(0, n).boxed()
                .sorted(Comparator.comparing((Integer i) -> remainders[i]).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .toList();
        for (int k = 0; k < leftover; k++) {
            int i = order.get(k);
            cents[i] = cents[i].add(BigDecimal.ONE);
        }

        List<Share> shares = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            shares.add(new Share(members.get(i), new Money(cents[i].movePointLeft(2), total.currency())));
        }
        return shares;
    }
}
