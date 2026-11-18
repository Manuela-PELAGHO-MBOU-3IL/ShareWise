package com.sharewise.identity.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AccountServiceIntegrationTest {

    @Autowired
    AccountService service;

    @Test
    void registeringStartsASessionThatIdentifiesTheAccount() {
        LoginResult result = service.register("sarah@example.com", "Sarah", "secret-password");

        CurrentAccount current = service.authenticate(result.token()).orElseThrow();
        assertEquals("sarah@example.com", current.email());
        assertEquals("Sarah", current.displayName());
    }

    @Test
    void anEmailCanOnlyBeUsedOnce() {
        service.register("sarah@example.com", "Sarah", "secret-password");

        assertThrows(EmailAlreadyUsedException.class,
                () -> service.register("SARAH@example.com", "Other", "another-password"));
    }

    @Test
    void loginChecksThePassword() {
        service.register("sarah@example.com", "Sarah", "secret-password");

        assertNotNull(service.login("sarah@example.com", "secret-password").token());
        assertThrows(InvalidCredentialsException.class, () -> service.login("sarah@example.com", "wrong-password"));
        assertThrows(InvalidCredentialsException.class, () -> service.login("nobody@example.com", "secret-password"));
    }

    @Test
    void afterLogoutTheTokenIsNoLongerAccepted() {
        String token = service.register("sarah@example.com", "Sarah", "secret-password").token();

        service.logout(token);

        assertTrue(service.authenticate(token).isEmpty());
        assertTrue(service.authenticate("made-up-token").isEmpty());
    }

    @Test
    void thePasswordCanBeChanged() {
        LoginResult result = service.register("sarah@example.com", "Sarah", "secret-password");

        service.changePassword(result.account().accountId(), "secret-password", "new-secret-password");

        assertThrows(InvalidCredentialsException.class, () -> service.login("sarah@example.com", "secret-password"));
        assertNotNull(service.login("sarah@example.com", "new-secret-password").token());
    }
}
