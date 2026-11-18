package com.sharewise.groups.domain;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * Aggregate root: a group of people sharing expenses.
 *
 * Invariants:
 *  - a name of 1 to 50 characters and a valid ISO currency;
 *  - at least one ADMIN;
 *  - no two members with the same name (case-insensitive).
 *
 * Permissions (who may do what):
 *  - any member can add new members;
 *  - only an ADMIN can change roles or remove someone else;
 *  - every member can remove themselves, i.e. leave the group.
 */
public final class Group {

    public static final int MAX_NAME_LENGTH = 50;

    private final GroupId id;
    private final String name;
    private final Currency currency;
    private final List<Membership> memberships = new ArrayList<>();

    private Group(GroupId id, String name, Currency currency) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = cleanName(name, "Group name");
        this.currency = Objects.requireNonNull(currency, "currency must not be null");
    }

    // The person who creates the group becomes its first ADMIN.
    public static Group create(String name, String currencyCode, String creatorName) {
        Group group = new Group(GroupId.newId(), name, toCurrency(currencyCode));
        group.memberships.add(new Membership(MemberId.newId(), cleanName(creatorName, "Member name"), Role.ADMIN));
        return group;
    }

    // Rebuilds an existing group, e.g. when loaded from the database.
    public static Group restore(GroupId id, String name, Currency currency, List<Membership> memberships) {
        Group group = new Group(id, name, currency);
        group.memberships.addAll(memberships);
        group.checkHasAdmin();
        return group;
    }

    public Membership addMember(String displayName) {
        String cleaned = cleanName(displayName, "Member name");
        boolean nameTaken = memberships.stream()
                .anyMatch(m -> m.getDisplayName().equalsIgnoreCase(cleaned));
        if (nameTaken) {
            throw new IllegalArgumentException("A member named '" + cleaned + "' already exists in this group");
        }
        Membership membership = new Membership(MemberId.newId(), cleaned, Role.MEMBER);
        memberships.add(membership);
        return membership;
    }

    // Changing or removing the last ADMIN is refused: a group must always keep one.
    public Membership changeRole(MemberId memberId, Role newRole) {
        Objects.requireNonNull(newRole, "role must not be null");
        Membership membership = findMembership(memberId);
        if (membership.isAdmin() && newRole != Role.ADMIN && adminCount() == 1) {
            throw new IllegalStateException("A group must keep at least one admin. Make another member admin first.");
        }
        membership.changeRole(newRole);
        return membership;
    }

    public Membership removeMember(MemberId memberId) {
        Membership membership = findMembership(memberId);
        if (membership.isAdmin() && adminCount() == 1) {
            throw new IllegalStateException("The last admin cannot leave the group. Make another member admin first.");
        }
        memberships.remove(membership);
        return membership;
    }

    // ----- Permission checks, called before a member-management use case -----

    public void checkCanAddMembers(MemberId actor) {
        requireMember(actor);
    }

    public void checkCanChangeRoles(MemberId actor) {
        requireAdmin(actor);
    }

    public void checkCanRemove(MemberId actor, MemberId target) {
        boolean leavingThemselves = requireMember(actor).getMemberId().equals(target);
        if (!leavingThemselves) {
            requireAdmin(actor);
        }
    }

    public boolean isMember(MemberId memberId) {
        return memberships.stream().anyMatch(m -> m.getMemberId().equals(memberId));
    }

    public GroupId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Currency getCurrency() {
        return currency;
    }

    // Read-only view: changes must go through the aggregate methods.
    public List<Membership> getMemberships() {
        return Collections.unmodifiableList(memberships);
    }

    private Membership findMembership(MemberId memberId) {
        return memberships.stream()
                .filter(m -> m.getMemberId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Member not found in this group"));
    }

    private Membership requireMember(MemberId actor) {
        return memberships.stream()
                .filter(m -> m.getMemberId().equals(actor))
                .findFirst()
                .orElseThrow(() -> new NotAllowedException("You are not a member of this group"));
    }

    private void requireAdmin(MemberId actor) {
        if (!requireMember(actor).isAdmin()) {
            throw new NotAllowedException("Only an administrator can do this");
        }
    }

    private long adminCount() {
        return memberships.stream().filter(Membership::isAdmin).count();
    }

    private void checkHasAdmin() {
        if (memberships.stream().noneMatch(Membership::isAdmin)) {
            throw new IllegalStateException("A group must have at least one admin");
        }
    }

    private static String cleanName(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(label + " must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private static Currency toCurrency(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            throw new IllegalArgumentException("Currency must not be blank");
        }
        try {
            return Currency.getInstance(currencyCode.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown currency: " + currencyCode);
        }
    }
}
