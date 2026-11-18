package com.sharewise.groups.infrastructure.persistence;

import com.sharewise.groups.domain.InvitationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** One row of the groups_invitation table. */
@Embeddable
public class InvitationEmbeddable {

    @Column(name = "code", nullable = false, length = 32)
    private String code;

    @Column(name = "guest_member_id", length = 36)
    private String guestMemberId;

    @Column(name = "invited_by", nullable = false, length = 36)
    private String invitedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private InvitationStatus status;

    protected InvitationEmbeddable() {
    }

    public InvitationEmbeddable(String code, String guestMemberId, String invitedBy, Instant createdAt,
                                Instant expiresAt, InvitationStatus status) {
        this.code = code;
        this.guestMemberId = guestMemberId;
        this.invitedBy = invitedBy;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public String getGuestMemberId() {
        return guestMemberId;
    }

    public String getInvitedBy() {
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
}
