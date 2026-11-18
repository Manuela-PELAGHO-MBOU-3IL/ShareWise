package com.sharewise.groups.domain;

import com.sharewise.shared.AccountId;
import com.sharewise.shared.MemberId;

import java.util.Objects;

/**
 * Entity inside the Group aggregate: a person's membership in a group.
 * A member is either linked to a user account, or a guest added by name only
 * (a guest can later join with an account through an invitation).
 * Only the Group aggregate root may change it.
 */
public final class Membership {

    private final MemberId memberId;
    private String displayName;
    private Role role;
    private AccountId accountId;

    public Membership(MemberId memberId, String displayName, Role role) {
        this(memberId, displayName, role, null);
    }

    public Membership(MemberId memberId, String displayName, Role role, AccountId accountId) {
        this.memberId = Objects.requireNonNull(memberId, "memberId must not be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.accountId = accountId;
    }

    public MemberId getMemberId() {
        return memberId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    // Null for a guest without an account.
    public AccountId getAccountId() {
        return accountId;
    }

    public boolean hasAccount() {
        return accountId != null;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    // Package-private on purpose: only Group can change a membership.
    void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "role must not be null");
    }

    void rename(String newDisplayName) {
        this.displayName = Objects.requireNonNull(newDisplayName, "displayName must not be null");
    }

    void linkAccount(AccountId account) {
        this.accountId = Objects.requireNonNull(account, "account must not be null");
    }
}
