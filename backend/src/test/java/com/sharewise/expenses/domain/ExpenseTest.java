package com.sharewise.expenses.domain;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseTest {

    private static final GroupId GROUP = GroupId.of("trip");
    private static final MemberId ALICE = MemberId.of("alice");
    private static final MemberId BEN = MemberId.of("ben");
    private static final MemberId CHLOE = MemberId.of("chloe");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 11);

    private static Money eur(String amount) {
        return Money.of(amount, "EUR");
    }

    private static Expense aliceAdvances90ForEveryone() {
        return Expense.record(GROUP, "Dinner", eur("90.00"), TODAY,
                List.of(new Payment(ALICE, eur("90.00"))),
                new EqualSplit(List.of(ALICE, BEN, CHLOE)));
    }

    private static Money sum(Map<MemberId, Money> amounts) {
        return amounts.values().stream().reduce(eur("0"), Money::add);
    }

    @Test
    void netAmountsFollowTheContractExample() {
        Expense expense = aliceAdvances90ForEveryone();

        Map<MemberId, Money> net = expense.netAmounts();

        assertEquals(eur("60.00"), net.get(ALICE));
        assertEquals(eur("-30.00"), net.get(BEN));
        assertEquals(eur("-30.00"), net.get(CHLOE));
        assertTrue(sum(net).isZero());
        assertEquals(1, expense.getVersion());
    }

    @Test
    void netAmountsAlwaysAddUpToZeroWithSeveralPayersAndRounding() {
        Expense expense = Expense.record(GROUP, "Groceries", eur("100.00"), TODAY,
                List.of(new Payment(ALICE, eur("70.00")), new Payment(BEN, eur("30.00"))),
                new EqualSplit(List.of(ALICE, BEN, CHLOE)));

        Map<MemberId, Money> net = expense.netAmounts();

        assertEquals(eur("36.66"), net.get(ALICE)); // 70.00 - 33.34
        assertEquals(eur("-3.33"), net.get(BEN));   // 30.00 - 33.33
        assertEquals(eur("-33.33"), net.get(CHLOE));
        assertTrue(sum(net).isZero());
    }

    @Test
    void aPayerWhoDoesNotTakePartIsOwedEverything() {
        Expense expense = Expense.record(GROUP, "Gift", eur("40.00"), TODAY,
                List.of(new Payment(ALICE, eur("40.00"))),
                new EqualSplit(List.of(BEN, CHLOE)));

        assertEquals(eur("40.00"), expense.netAmounts().get(ALICE));
        assertEquals(List.of(ALICE, BEN, CHLOE), List.copyOf(expense.involvedMembers()));
    }

    @Test
    void paymentsMustAddUpToTheTotal() {
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, "Dinner", eur("90.00"), TODAY,
                List.of(new Payment(ALICE, eur("80.00"))),
                new EqualSplit(List.of(ALICE, BEN))));
    }

    @Test
    void aPayerCannotAppearTwice() {
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, "Dinner", eur("90.00"), TODAY,
                List.of(new Payment(ALICE, eur("45.00")), new Payment(ALICE, eur("45.00"))),
                new EqualSplit(List.of(ALICE, BEN))));
    }

    @Test
    void anExpenseNeedsADescriptionAPositiveTotalAndAPayer() {
        EqualSplit split = new EqualSplit(List.of(ALICE));
        List<Payment> alicePays = List.of(new Payment(ALICE, eur("10.00")));
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, " ", eur("10.00"), TODAY, alicePays, split));
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, "Taxi", eur("0.00"), TODAY, List.of(), split));
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, "Taxi", eur("10.00"), TODAY, List.of(), split));
        assertThrows(IllegalArgumentException.class, () -> new Payment(ALICE, eur("-5.00")));
    }

    @Test
    void correctingReplacesTheContentAndIncreasesTheVersion() {
        Expense expense = aliceAdvances90ForEveryone();

        expense.correct("Dinner and drinks", eur("120.00"), TODAY,
                List.of(new Payment(BEN, eur("120.00"))),
                new WeightedSplit(Map.of(ALICE, java.math.BigDecimal.ONE, BEN, java.math.BigDecimal.ONE)));

        assertEquals(2, expense.getVersion());
        assertEquals("Dinner and drinks", expense.getDescription());
        assertEquals(eur("-60.00"), expense.netAmounts().get(ALICE));
        assertEquals(eur("60.00"), expense.netAmounts().get(BEN));
        assertTrue(sum(expense.netAmounts()).isZero());
    }

    @Test
    void anInvalidCorrectionLeavesTheExpenseUnchanged() {
        Expense expense = aliceAdvances90ForEveryone();

        assertThrows(IllegalArgumentException.class, () -> expense.correct("Dinner", eur("120.00"), TODAY,
                List.of(new Payment(ALICE, eur("90.00"))),
                new EqualSplit(List.of(ALICE, BEN, CHLOE))));

        assertEquals(1, expense.getVersion());
        assertEquals(eur("90.00"), expense.getTotal());
    }

    @Test
    void aDeletedExpenseCannotBeChangedAnymore() {
        Expense expense = aliceAdvances90ForEveryone();

        expense.delete();

        assertTrue(expense.isDeleted());
        assertEquals(2, expense.getVersion());
        assertThrows(IllegalStateException.class, expense::delete);
        assertThrows(IllegalStateException.class, () -> expense.correct("Dinner", eur("90.00"), TODAY,
                List.of(new Payment(ALICE, eur("90.00"))), new EqualSplit(List.of(ALICE))));
    }

    @Test
    void anExpenseKeepsTheAmountEnteredInAnotherCurrency() {
        OriginalAmount original = new OriginalAmount(Money.of("108.00", "USD"), new java.math.BigDecimal("0.9259259259"));
        Expense expense = Expense.record(GROUP, "Taxi", eur("100.00"), TODAY,
                List.of(new Payment(ALICE, eur("100.00"))), new EqualSplit(List.of(ALICE, BEN)), original);

        assertEquals(original, expense.getOriginal().orElseThrow());
        assertEquals(eur("50.00"), expense.netAmounts().get(ALICE)); // balances only use the group currency

        expense.correct("Taxi", eur("100.00"), TODAY, List.of(new Payment(ALICE, eur("100.00"))),
                new EqualSplit(List.of(ALICE, BEN)));
        assertTrue(expense.getOriginal().isEmpty());
    }

    @Test
    void theOriginalAmountMustBeInAnotherCurrencyWithAPositiveRate() {
        assertThrows(IllegalArgumentException.class, () -> Expense.record(GROUP, "Taxi", eur("100.00"), TODAY,
                List.of(new Payment(ALICE, eur("100.00"))), new EqualSplit(List.of(ALICE)),
                new OriginalAmount(eur("100.00"), java.math.BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class,
                () -> new OriginalAmount(Money.of("108.00", "USD"), java.math.BigDecimal.ZERO));
    }
}
