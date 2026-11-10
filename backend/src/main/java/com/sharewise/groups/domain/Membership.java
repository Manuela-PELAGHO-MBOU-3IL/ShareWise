package com.sharewise.groups.domain;

import com.sharewise.shared.MemberId;

import java.util.Objects;

/**
 * Entity inside the Group aggregate: a person's membership in a group.
 * Only the Group aggregate root may change it.
 */
public final class Membership {

    private final MemberId memberId;
    private final String displayName;
    private Role role;

    public Membership(MemberId memberId, String displayName, Role role) {
        this.memberId = Objects.requireNonNull(memberId, "memberId must not be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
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

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    // Package-private on purpose: only Group can change a role.
    void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "role must not be null");
    }
}
