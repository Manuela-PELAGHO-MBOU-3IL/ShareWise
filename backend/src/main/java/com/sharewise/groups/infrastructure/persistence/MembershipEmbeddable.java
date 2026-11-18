package com.sharewise.groups.infrastructure.persistence;

import com.sharewise.groups.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** One row of the groups_membership table. account_id is empty for a guest. */
@Embeddable
public class MembershipEmbeddable {

    @Column(name = "member_id", nullable = false, length = 36)
    private String memberId;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_role", nullable = false, length = 10)
    private Role role;

    @Column(name = "account_id", length = 36)
    private String accountId;

    protected MembershipEmbeddable() {
    }

    public MembershipEmbeddable(String memberId, String displayName, Role role, String accountId) {
        this.memberId = memberId;
        this.displayName = displayName;
        this.role = role;
        this.accountId = accountId;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    public String getAccountId() {
        return accountId;
    }
}
