package com.sharewise.groups.domain;

import com.sharewise.shared.MemberId;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;

/**
 * Entity inside the Group aggregate: an invitation link to join the group.
 * The code is a long random value that is put in the link (/invite/{code}).
 *
 * It either targets an existing guest member (the person takes over that place
 * and keeps its expenses), or nobody in particular (a new member is created).
 * An invitation is valid for 7 days and can be used once.
 */
public final class Invitation {

    public static final Duration VALIDITY = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String code;
    private final MemberId guestMemberId;
    private final MemberId invitedBy;
    private final Instant createdAt;
    private final Instant expiresAt;
    private InvitationStatus status;

    public Invitation(String code, MemberId guestMemberId, MemberId invitedBy,
                      Instant createdAt, Instant expiresAt, InvitationStatus status) {
        this.code = Objects.requireNonNull(code, "code must not be null");
        this.guestMemberId = guestMemberId;
        this.invitedBy = Objects.requireNonNull(invitedBy, "invitedBy must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    static Invitation create(MemberId guestMemberId, MemberId invitedBy, Instant now) {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new Invitation(code, guestMemberId, invitedBy, now, now.plus(VALIDITY), InvitationStatus.PENDING);
    }

    public boolean isPending(Instant now) {
        return status == InvitationStatus.PENDING && now.isBefore(expiresAt);
    }

    public boolean isExpired(Instant now) {
        return status == InvitationStatus.PENDING && !now.isBefore(expiresAt);
    }

    public String getCode() {
        return code;
    }

    // Null when the invitation is for a new person.
    public MemberId getGuestMemberId() {
        return guestMemberId;
    }

    public MemberId getInvitedBy() {
        return invitedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    void markAccepted() {
        this.status = InvitationStatus.ACCEPTED;
    }

    void revoke() {
        this.status = InvitationStatus.REVOKED;
    }
}
