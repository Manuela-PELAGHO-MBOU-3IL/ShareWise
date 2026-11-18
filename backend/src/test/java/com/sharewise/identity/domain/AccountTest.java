package com.sharewise.identity.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    @Test
    void emailIsStoredInLowerCaseAndNameIsTrimmed() {
        Account account = Account.register("  Sarah@Example.COM ", "  Sarah ", "hash");

        assertEquals("sarah@example.com", account.getEmail());
        assertEquals("Sarah", account.getDisplayName());
    }

    @Test
    void invalidAccountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Account.register("not-an-email", "Sarah", "hash"));
        assertThrows(IllegalArgumentException.class, () -> Account.register("sarah@example.com", " ", "hash"));
        assertThrows(IllegalArgumentException.class, () -> Account.register("sarah@example.com", "x".repeat(51), "hash"));
    }

    @Test
    void shortPasswordsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Account.checkPasswordStrength("1234567"));
        assertThrows(IllegalArgumentException.class, () -> Account.checkPasswordStrength(null));
        assertDoesNotThrow(() -> Account.checkPasswordStrength("12345678"));
    }
}
