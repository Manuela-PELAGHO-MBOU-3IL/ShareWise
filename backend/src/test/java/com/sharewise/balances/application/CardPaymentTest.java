package com.sharewise.balances.application;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class CardPaymentTest {

    private static String nextYear() {
        return String.format("12/%02d", (YearMonth.now().getYear() + 1) % 100);
    }

    @Test
    void acceptsValidCardAndIgnoresSpaces() {
        CardPayment card = CardPayment.of("Alice Martin", "4242 4242 4242 4242", nextYear(), "123");

        assertEquals("4242424242424242", card.number());
        assertEquals("4242", card.last4());
    }

    @Test
    void rejectsNumberThatFailsLuhnCheck() {
        assertThrows(IllegalArgumentException.class,
                () -> CardPayment.of("Alice", "4242 4242 4242 4241", nextYear(), "123"));
    }

    @Test
    void rejectsExpiredCard() {
        assertThrows(IllegalArgumentException.class,
                () -> CardPayment.of("Alice", "4242424242424242", "01/20", "123"));
    }

    @Test
    void rejectsBadExpiryFormatAndBadCvcAndMissingHolder() {
        assertThrows(IllegalArgumentException.class,
                () -> CardPayment.of("Alice", "4242424242424242", "13/30", "123"));
        assertThrows(IllegalArgumentException.class,
                () -> CardPayment.of("Alice", "4242424242424242", nextYear(), "12"));
        assertThrows(IllegalArgumentException.class,
                () -> CardPayment.of(" ", "4242424242424242", nextYear(), "123"));
    }

    @Test
    void toStringNeverShowsTheFullNumberOrTheCode() {
        String text = CardPayment.of("Alice", "4242424242424242", nextYear(), "123").toString();

        assertFalse(text.contains("4242424242424242"));
        assertFalse(text.contains("123"));
        assertTrue(text.contains("4242"));
    }
}
