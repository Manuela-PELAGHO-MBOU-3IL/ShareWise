package com.sharewise.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {

    @Test
    void amountIsAlwaysStoredWithTwoDecimals() {
        Money money = Money.of("90", "EUR");
        assertEquals(new BigDecimal("90.00"), money.amount());
        assertEquals("90.00 EUR", money.toString());
    }

    @Test
    void fractionsOfACentAreRejected() {
        assertThrows(ArithmeticException.class, () -> Money.of("12.345", "EUR"));
    }

    @Test
    void addAndSubtractReturnNewMoneyAndKeepOriginalUnchanged() {
        Money ten = Money.of("10.00", "EUR");
        Money five = Money.of("5.00", "EUR");

        assertEquals(Money.of("15.00", "EUR"), ten.add(five));
        assertEquals(Money.of("5.00", "EUR"), ten.subtract(five));
        assertEquals(Money.of("10.00", "EUR"), ten); // immuable : ten n'a pas change
    }

    @Test
    void differentCurrenciesCannotBeCombined() {
        Money euros = Money.of("10.00", "EUR");
        Money dollars = Money.of("10.00", "USD");
        assertThrows(IllegalArgumentException.class, () -> euros.add(dollars));
    }

    @Test
    void allocateSplitsWithoutLosingACent() {
        List<Money> shares = Money.of("100.00", "EUR").allocate(3);

        assertEquals(List.of(Money.of("33.34", "EUR"), Money.of("33.33", "EUR"), Money.of("33.33", "EUR")), shares);
        assertEquals(Money.of("100.00", "EUR"), sum(shares));
    }

    @Test
    void allocateWorksForNegativeAmounts() {
        List<Money> shares = Money.of("-100.00", "EUR").allocate(3);

        assertEquals(List.of(Money.of("-33.34", "EUR"), Money.of("-33.33", "EUR"), Money.of("-33.33", "EUR")), shares);
        assertEquals(Money.of("-100.00", "EUR"), sum(shares));
    }

    @Test
    void allocateRequiresAtLeastOnePart() {
        assertThrows(IllegalArgumentException.class, () -> Money.of("10.00", "EUR").allocate(0));
    }

    @Test
    void signHelpers() {
        assertTrue(Money.of("0", "EUR").isZero());
        assertTrue(Money.of("1", "EUR").isPositive());
        assertTrue(Money.of("-1", "EUR").isNegative());
        assertEquals(Money.of("-7.50", "EUR"), Money.of("7.50", "EUR").negate());
    }

    private static Money sum(List<Money> parts) {
        Money total = Money.zero(parts.get(0).currency());
        for (Money part : parts) {
            total = total.add(part);
        }
        return total;
    }
}
