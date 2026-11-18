package com.sharewise.identity.application;

import com.sharewise.identity.domain.Account;
import com.sharewise.identity.infrastructure.persistence.AccountEntity;
import com.sharewise.identity.infrastructure.persistence.AccountRepository;
import com.sharewise.identity.infrastructure.persistence.SessionEntity;
import com.sharewise.identity.infrastructure.persistence.SessionRepository;
import com.sharewise.shared.AccountId;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/**
 * Application service of the identity module: sign-up, login, logout and
 * recognising the account behind a session token.
 *
 * Passwords are hashed with BCrypt. A session is a long random token stored in the
 * database; the frontend keeps it in an HttpOnly cookie.
 */
@Service
public class AccountService {

    static final Duration SESSION_DURATION = Duration.ofDays(30);

    private final AccountRepository accounts;
    private final SessionRepository sessions;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountRepository accounts, SessionRepository sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @Transactional
    public LoginResult register(String email, String displayName, String rawPassword) {
        Account.checkPasswordStrength(rawPassword);
        String normalizedEmail = Account.normalizeEmail(email);
        if (accounts.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyUsedException();
        }
        Account account = Account.register(normalizedEmail, displayName, passwordEncoder.encode(rawPassword));
        accounts.save(AccountEntity.fromDomain(account));
        return startSession(account);
    }

    @Transactional
    public LoginResult login(String email, String rawPassword) {
        if (email == null || rawPassword == null) {
            throw new InvalidCredentialsException();
        }
        Account account = accounts.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .map(AccountEntity::toDomain)
                .filter(found -> passwordEncoder.matches(rawPassword, found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return startSession(account);
    }

    @Transactional
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            sessions.deleteById(token);
        }
    }

    // Used by the authentication filter on every request.
    @Transactional
    public Optional<CurrentAccount> authenticate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        Optional<SessionEntity> session = sessions.findById(token);
        if (session.isEmpty()) {
            return Optional.empty();
        }
        if (session.get().getExpiresAt().isBefore(Instant.now())) {
            sessions.delete(session.get());
            return Optional.empty();
        }
        return accounts.findById(session.get().getAccountId())
                .map(AccountEntity::toDomain)
                .map(AccountService::toView);
    }

    @Transactional
    public CurrentAccount rename(AccountId accountId, String newDisplayName) {
        Account account = load(accountId);
        account.rename(newDisplayName);
        accounts.save(AccountEntity.fromDomain(account));
        return toView(account);
    }

    @Transactional
    public void changePassword(AccountId accountId, String currentPassword, String newPassword) {
        Account account = load(accountId);
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        Account.checkPasswordStrength(newPassword);
        account.changePasswordHash(passwordEncoder.encode(newPassword));
        accounts.save(AccountEntity.fromDomain(account));
    }

    private Account load(AccountId accountId) {
        return accounts.findById(accountId.value())
                .map(AccountEntity::toDomain)
                .orElseThrow(InvalidCredentialsException::new);
    }

    private LoginResult startSession(Account account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.save(new SessionEntity(token, account.getId().value(), Instant.now().plus(SESSION_DURATION)));
        return new LoginResult(token, toView(account));
    }

    private static CurrentAccount toView(Account account) {
        return new CurrentAccount(account.getId(), account.getEmail(), account.getDisplayName());
    }
}
