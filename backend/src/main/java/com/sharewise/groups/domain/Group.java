package com.sharewise.groups.domain;

import com.sharewise.shared.AccountId;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate root: a group of people sharing expenses.
 *
 * Invariants:
 *  - a name of 1 to 50 characters and a valid ISO currency;
 *  - at least one ADMIN;
 *  - no two members with the same name (case-insensitive);
 *  - a user account appears at most once in a group.
 *
 * Permissions (who may do what):
 *  - any member can add new members and create invitation links;
 *  - only an ADMIN can change roles or remove someone else;
 *  - a member can rename themselves, an ADMIN can rename anyone;
 *  - every member can remove themselves, i.e. leave the group.
 */
public final class Group {

    public static final int MAX_NAME_LENGTH = 50;

    private final GroupId id;
    private final String name;
    private final Currency currency;
    private final List<Membership> memberships = new ArrayList<>();
    private final List<Invitation> invitations = new ArrayList<>();

    private Group(GroupId id, String name, Currency currency) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = cleanName(name, "Group name");
        this.currency = Objects.requireNonNull(currency, "currency must not be null");
    }

    // The person who creates the group becomes its first ADMIN.
    public static Group create(String name, String currencyCode, String creatorName) {
        return create(name, currencyCode, creatorName, null);
    }

    public static Group create(String name, String currencyCode, String creatorName, AccountId creatorAccount) {
        Group group = new Group(GroupId.newId(), name, toCurrency(currencyCode));
        group.memberships.add(new Membership(MemberId.newId(), cleanName(creatorName, "Member name"), Role.ADMIN,
                creatorAccount));
        return group;
    }

    // Rebuilds an existing group, e.g. when loaded from the database.
    public static Group restore(GroupId id, String name, Currency currency, List<Membership> memberships) {
        return restore(id, name, currency, memberships, List.of());
    }

    public static Group restore(GroupId id, String name, Currency currency, List<Membership> memberships,
                                List<Invitation> invitations) {
        Group group = new Group(id, name, currency);
        group.memberships.addAll(memberships);
        group.invitations.addAll(invitations);
        group.checkHasAdmin();
        return group;
    }

    // ----- Members -----

    public Membership addMember(String displayName) {
        String cleaned = cleanName(displayName, "Member name");
        checkNameIsFree(cleaned, null);
        Membership membership = new Membership(MemberId.newId(), cleaned, Role.MEMBER);
        memberships.add(membership);
        return membership;
    }

    public Membership renameMember(MemberId memberId, String newDisplayName) {
        Membership membership = findMembership(memberId);
        String cleaned = cleanName(newDisplayName, "Member name");
        checkNameIsFree(cleaned, memberId);
        membership.rename(cleaned);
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
        invitations.stream()
                .filter(i -> memberId.equals(i.getGuestMemberId()) && i.getStatus() == InvitationStatus.PENDING)
                .forEach(Invitation::revoke);
        return membership;
    }

    public Optional<MemberId> memberIdOf(AccountId accountId) {
        return memberships.stream()
                .filter(m -> accountId != null && accountId.equals(m.getAccountId()))
                .map(Membership::getMemberId)
                .findFirst();
    }

    // ----- Invitations -----

    // With a guest member: the invited person takes over that place. Without: a new member is created.
    public Invitation invite(MemberId actor, MemberId guestMemberId, Instant now) {
        checkCanAddMembers(actor);
        if (guestMemberId != null) {
            Membership guest = findMembership(guestMemberId);
            if (guest.hasAccount()) {
                throw new IllegalStateException(guest.getDisplayName() + " already has an account in this group");
            }
            // Only the newest link for a guest stays valid.
            invitations.stream()
                    .filter(i -> guestMemberId.equals(i.getGuestMemberId()) && i.getStatus() == InvitationStatus.PENDING)
                    .forEach(Invitation::revoke);
        }
        Invitation invitation = Invitation.create(guestMemberId, actor, now);
        invitations.add(invitation);
        return invitation;
    }

    // The member who created the invitation, or an ADMIN, can cancel it.
    public void revokeInvitation(MemberId actor, String code) {
        Invitation invitation = findInvitation(code);
        boolean ownInvitation = invitation.getInvitedBy().equals(requireMember(actor).getMemberId());
        if (!ownInvitation) {
            requireAdmin(actor);
        }
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new IllegalStateException("This invitation is no longer active");
        }
        invitation.revoke();
    }

    public Membership acceptInvitation(String code, AccountId account, String accountName, Instant now) {
        Objects.requireNonNull(account, "account must not be null");
        Invitation invitation = findInvitation(code);
        if (!invitation.isPending(now)) {
            throw new IllegalStateException("This invitation has expired or has already been used");
        }
        if (memberIdOf(account).isPresent()) {
            throw new IllegalStateException("You are already a member of this group");
        }

        Membership membership;
        if (invitation.getGuestMemberId() != null) {
            membership = memberships.stream()
                    .filter(m -> m.getMemberId().equals(invitation.getGuestMemberId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("This invitation is no longer valid"));
            if (membership.hasAccount()) {
                throw new IllegalStateException("This place in the group is already taken");
            }
            membership.linkAccount(account);
        } else {
            membership = new Membership(MemberId.newId(), freeNameFor(cleanName(accountName, "Member name")),
                    Role.MEMBER, account);
            memberships.add(membership);
        }
        invitation.markAccepted();
        return membership;
    }

    public Invitation findInvitation(String code) {
        return invitations.stream()
                .filter(i -> i.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found"));
    }

    public List<Invitation> pendingInvitations(Instant now) {
        return invitations.stream().filter(i -> i.isPending(now)).toList();
    }

    // ----- Permission checks, called before a use case started by a member -----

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

    public void checkCanRename(MemberId actor, MemberId target) {
        checkCanRemove(actor, target);
    }

    // ----- Queries -----

    public boolean isMember(MemberId memberId) {
        return memberships.stream().anyMatch(m -> m.getMemberId().equals(memberId));
    }

    public Membership getMembership(MemberId memberId) {
        return findMembership(memberId);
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

    // Read-only views: changes must go through the aggregate methods.
    public List<Membership> getMemberships() {
        return Collections.unmodifiableList(memberships);
    }

    public List<Invitation> getInvitations() {
        return Collections.unmodifiableList(invitations);
    }

    // ----- Internal helpers -----

    private void checkNameIsFree(String name, MemberId except) {
        boolean nameTaken = memberships.stream()
                .filter(m -> !m.getMemberId().equals(except))
                .anyMatch(m -> m.getDisplayName().equalsIgnoreCase(name));
        if (nameTaken) {
            throw new IllegalArgumentException("A member named '" + name + "' already exists in this group");
        }
    }

    // "Ben" is taken? Then "Ben (2)", "Ben (3)"...
    private String freeNameFor(String wanted) {
        String candidate = wanted;
        for (int n = 2; isNameTaken(candidate); n++) {
            String suffix = " (" + n + ")";
            String base = wanted.length() + suffix.length() > MAX_NAME_LENGTH
                    ? wanted.substring(0, MAX_NAME_LENGTH - suffix.length())
                    : wanted;
            candidate = base + suffix;
        }
        return candidate;
    }

    private boolean isNameTaken(String name) {
        return memberships.stream().anyMatch(m -> m.getDisplayName().equalsIgnoreCase(name));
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
