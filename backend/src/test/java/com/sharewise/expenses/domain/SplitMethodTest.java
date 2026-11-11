package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SplitMethodTest {

    private static final MemberId ALICE = MemberId.of("alice");
    private static final MemberId BEN = MemberId.of("ben");
    private static final MemberId CHLOE = MemberId.of("chloe");

    private static Money eur(String amount) {
        return Money.of(amount, "EUR");
    }

    private static List<String> amounts(List<Share> shares) {
        return shares.stream().map(s -> s.amount().amount().toPlainString()).toList();
    }

    private static Map<MemberId, BigDecimal> values(String alice, String ben, String chloe) {
        Map<MemberId, BigDecimal> values = new LinkedHashMap<>();
        values.put(ALICE, new BigDecimal(alice));
        values.put(BEN, new BigDecimal(ben));
        values.put(CHLOE, new BigDecimal(chloe));
        return values;
    }

    // ----- Equal split -----

    @Test
    void equalSplitOf100ForThreeGivesTheExtraCentToTheFirstParticipant() {
        List<Share> shares = new EqualSplit(List.of(ALICE, BEN, CHLOE)).computeShares(eur("100.00"));
        assertEquals(List.of("33.34", "33.33", "33.33"), amounts(shares));
    }

    @Test
    void equalSplitSpreadsSeveralLeftoverCents() {
        List<Share> shares = new EqualSplit(List.of(ALICE, BEN, CHLOE)).computeShares(eur("0.05"));
        assertEquals(List.of("0.02", "0.02", "0.01"), amounts(shares));
    }

    @Test
    void equalSplitRejectsNoParticipantAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> new EqualSplit(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new EqualSplit(List.of(ALICE, ALICE)));
    }

    // ----- Exact split -----

    @Test
    void exactSplitKeepsTheGivenAmounts() {
        List<Share> shares = new ExactSplit(values("50.00", "30.00", "20.00")).computeShares(eur("100.00"));
        assertEquals(List.of("50.00", "30.00", "20.00"), amounts(shares));
    }

    @Test
    void exactSplitMustAddUpToTheTotal() {
        ExactSplit split = new ExactSplit(values("50.00", "30.00", "19.99"));
        assertThrows(IllegalArgumentException.class, () -> split.computeShares(eur("100.00")));
    }

    @Test
    void exactSplitRejectsFractionsOfACent() {
        ExactSplit split = new ExactSplit(values("50.005", "30.00", "19.995"));
        assertThrows(IllegalArgumentException.class, () -> split.computeShares(eur("100.00")));
    }

    // ----- Percentage split -----

    @Test
    void percentageSplitComputesEachPart() {
        List<Share> shares = new PercentageSplit(values("50", "30", "20")).computeShares(eur("80.00"));
        assertEquals(List.of("40.00", "24.00", "16.00"), amounts(shares));
    }

    @Test
    void percentageSplitDoesNotLoseACent() {
        // 33.33 % + 33.33 % + 33.34 % of 10.00 = 3.333 + 3.333 + 3.334 -> one leftover cent
        List<Share> shares = new PercentageSplit(values("33.33", "33.33", "33.34")).computeShares(eur("10.00"));
        assertEquals(List.of("3.33", "3.33", "3.34"), amounts(shares));
    }

    @Test
    void percentagesMustAddUpTo100() {
        assertThrows(IllegalArgumentException.class, () -> new PercentageSplit(values("50", "30", "10")));
        assertThrows(IllegalArgumentException.class, () -> new PercentageSplit(values("50", "60", "-10")));
    }

    // ----- Weighted split -----

    @Test
    void weightedSplitFollowsTheWeights() {
        List<Share> shares = new WeightedSplit(values("2", "1", "1")).computeShares(eur("100.00"));
        assertEquals(List.of("50.00", "25.00", "25.00"), amounts(shares));
    }

    @Test
    void weightedSplitGivesLeftoverCentsToTheLargestRemainders() {
        // 100 * 1/3 = 33.333..., the leftover cent goes to the first participant on a tie
        List<Share> shares = new WeightedSplit(values("1", "1", "1")).computeShares(eur("100.00"));
        assertEquals(List.of("33.34", "33.33", "33.33"), amounts(shares));

        // 10.00 with weights 1, 2, 4: 1.428..., 2.857..., 5.714... -> 1.43, 2.86, 5.71
        List<Share> uneven = new WeightedSplit(values("1", "2", "4")).computeShares(eur("10.00"));
        assertEquals(List.of("1.43", "2.86", "5.71"), amounts(uneven));
    }

    @Test
    void weightsMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new WeightedSplit(values("1", "0", "1")));
    }

    @Test
    void factoryBuildsTheRightMethod() {
        SplitMethod equal = SplitMethod.of(SplitType.EQUAL, List.of(ALICE, BEN), Map.of());
        SplitMethod weighted = SplitMethod.of(SplitType.WEIGHTED, List.of(), values("1", "1", "2"));
        assertEquals(SplitType.EQUAL, equal.type());
        assertEquals(SplitType.WEIGHTED, weighted.type());
    }
}
