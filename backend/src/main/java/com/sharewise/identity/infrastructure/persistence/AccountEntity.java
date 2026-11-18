package com.sharewise.identity.infrastructure.persistence;

import com.sharewise.identity.domain.Account;
import com.sharewise.shared.AccountId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Persistence model of an account (table identity_account). */
@Entity
@Table(name = "identity_account")
public class AccountEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    protected AccountEntity() {
    }

    public static AccountEntity fromDomain(Account account) {
        AccountEntity entity = new AccountEntity();
        entity.id = account.getId().value();
        entity.email = account.getEmail();
        entity.displayName = account.getDisplayName();
        entity.passwordHash = account.getPasswordHash();
        return entity;
    }

    public Account toDomain() {
        return Account.restore(AccountId.of(id), email, displayName, passwordHash);
    }
}
