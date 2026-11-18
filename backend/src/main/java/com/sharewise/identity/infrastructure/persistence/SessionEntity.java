package com.sharewise.identity.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A login session (table identity_session): the token is the primary key. */
@Entity
@Table(name = "identity_session")
public class SessionEntity {

    @Id
    @Column(length = 64)
    private String token;

    @Column(name = "account_id", nullable = false, length = 36)
    private String accountId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected SessionEntity() {
    }

    public SessionEntity(String token, String accountId, Instant expiresAt) {
        this.token = token;
        this.accountId = accountId;
        this.expiresAt = expiresAt;
    }

    public String getToken() {
        return token;
    }

    public String getAccountId() {
        return accountId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
