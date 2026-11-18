package com.sharewise.identity.domain;

import com.sharewise.shared.AccountId;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Aggregate root of the identity module: a person who can log in.
 *
 * Invariants:
 *  - a valid e-mail address, stored in lower case (it is the login);
 *  - a display name of 1 to 50 characters;
 *  - only the hash of the password is kept, never the password itself.
 */
public final class Account {

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MIN_PASSWORD_LENGTH = 8;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final AccountId id;
    private final String email;
    private String displayName;
    private String passwordHash;

    private Account(AccountId id, String email, String displayName, String passwordHash) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.email = normalizeEmail(email);
        this.displayName = cleanName(displayName);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
    }

    public static Account register(String email, String displayName, String passwordHash) {
        return new Account(AccountId.newId(), email, displayName, passwordHash);
    }

    public static Account restore(AccountId id, String email, String displayName, String passwordHash) {
        return new Account(id, email, displayName, passwordHash);
    }

    // Checked before hashing, because the hash hides the original length.
    public static void checkPasswordStrength(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("The password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    public static String normalizeEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Please enter a valid e-mail address");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void rename(String newDisplayName) {
        this.displayName = cleanName(newDisplayName);
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = Objects.requireNonNull(newPasswordHash, "passwordHash must not be null");
    }

    public AccountId getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    private static String cleanName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }
}
