package com.sharewise.groups.domain;

import com.sharewise.shared.AccountId;
import com.sharewise.shared.MemberId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class GroupTest {

    @Test
    void creatorBecomesTheFirstMemberAndAdmin() {
        Group group = Group.create("Voyage Rome", "EUR", "Alice");

        assertEquals("Voyage Rome", group.getName());
        assertEquals("EUR", group.getCurrency().getCurrencyCode());
        assertEquals(1, group.getMemberships().size());
        Membership creator = group.getMemberships().get(0);
        assertEquals("Alice", creator.getDisplayName());
        assertEquals(Role.ADMIN, creator.getRole());
    }

    @Test
    void namesAreTrimmedAndCurrencyIsUppercased() {
        Group group = Group.create("  Coloc  ", "eur", "  Alice ");

        assertEquals("Coloc", group.getName());
        assertEquals("EUR", group.getCurrency().getCurrencyCode());
        assertEquals("Alice", group.getMemberships().get(0).getDisplayName());
    }

    @Test
    void invalidGroupsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Group.create(" ", "EUR", "Alice"));
        assertThrows(IllegalArgumentException.class, () -> Group.create("x".repeat(51), "EUR", "Alice"));
        assertThrows(IllegalArgumentException.class, () -> Group.create("Coloc", "XYZ", "Alice"));
        assertThrows(IllegalArgumentException.class, () -> Group.create("Coloc", "EUR", ""));
    }

    @Test
    void addedMembersGetTheMemberRole() {
        Group group = Group.create("Coloc", "EUR", "Alice");

        Membership ben = group.addMember("Ben");

        assertEquals(Role.MEMBER, ben.getRole());
        assertEquals(2, group.getMemberships().size());
        assertTrue(group.isMember(ben.getMemberId()));
    }

    @Test
    void twoMembersCannotHaveTheSameName() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        group.addMember("Ben");

        assertThrows(IllegalArgumentException.class, () -> group.addMember("ben"));
        assertThrows(IllegalArgumentException.class, () -> group.addMember("ALICE"));
        assertEquals(2, group.getMemberships().size());
    }

    @Test
    void membershipsCannotBeModifiedFromOutside() {
        Group group = Group.create("Coloc", "EUR", "Alice");

        assertThrows(UnsupportedOperationException.class, () -> group.getMemberships().clear());
    }

    @Test
    void aMemberCanBePromotedToAdminAndBack() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        Membership ben = group.addMember("Ben");

        group.changeRole(ben.getMemberId(), Role.ADMIN);
        assertEquals(Role.ADMIN, ben.getRole());

        group.changeRole(ben.getMemberId(), Role.MEMBER);
        assertEquals(Role.MEMBER, ben.getRole());
    }

    @Test
    void theLastAdminCannotBeDemoted() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        Membership alice = group.getMemberships().get(0);

        assertThrows(IllegalStateException.class, () -> group.changeRole(alice.getMemberId(), Role.MEMBER));
        assertEquals(Role.ADMIN, alice.getRole());
    }

    @Test
    void aMemberCanBeRemoved() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        Membership ben = group.addMember("Ben");

        group.removeMember(ben.getMemberId());

        assertFalse(group.isMember(ben.getMemberId()));
        assertEquals(1, group.getMemberships().size());
    }

    @Test
    void theLastAdminCannotBeRemovedButAnotherAdminCan() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        Membership alice = group.getMemberships().get(0);
        Membership ben = group.addMember("Ben");

        assertThrows(IllegalStateException.class, () -> group.removeMember(alice.getMemberId()));

        group.changeRole(ben.getMemberId(), Role.ADMIN);
        group.removeMember(alice.getMemberId());
        assertFalse(group.isMember(alice.getMemberId()));
    }

    @Test
    void unknownMembersAreRejected() {
        Group group = Group.create("Coloc", "EUR", "Alice");

        assertThrows(IllegalArgumentException.class, () -> group.removeMember(MemberId.newId()));
        assertThrows(IllegalArgumentException.class,
                () -> group.changeRole(MemberId.newId(), Role.ADMIN));
    }

    // ----- Permissions -----

    @Test
    void anyMemberCanAddMembersButAStrangerCannot() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        Membership ben = group.addMember("Ben");

        assertDoesNotThrow(() -> group.checkCanAddMembers(ben.getMemberId()));
        assertThrows(NotAllowedException.class, () -> group.checkCanAddMembers(MemberId.newId()));
    }

    @Test
    void onlyAnAdminCanChangeRoles() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        MemberId alice = group.getMemberships().get(0).getMemberId();
        Membership ben = group.addMember("Ben");

        assertDoesNotThrow(() -> group.checkCanChangeRoles(alice));
        assertThrows(NotAllowedException.class, () -> group.checkCanChangeRoles(ben.getMemberId()));
    }

    @Test
    void aMemberCanLeaveButCannotRemoveSomeoneElse() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        MemberId alice = group.getMemberships().get(0).getMemberId();
        MemberId ben = group.addMember("Ben").getMemberId();
        MemberId chloe = group.addMember("Chloe").getMemberId();

        assertDoesNotThrow(() -> group.checkCanRemove(ben, ben));
        assertThrows(NotAllowedException.class, () -> group.checkCanRemove(ben, chloe));
        assertDoesNotThrow(() -> group.checkCanRemove(alice, chloe));
    }

    // ----- Accounts and invitations -----

    private static final Instant NOW = Instant.parse("2026-11-18T12:00:00Z");

    @Test
    void theCreatorCanBeLinkedToTheirAccount() {
        AccountId sarah = AccountId.newId();
        Group group = Group.create("Coloc", "EUR", "Sarah", sarah);

        assertEquals(group.getMemberships().get(0).getMemberId(), group.memberIdOf(sarah).orElseThrow());
        assertTrue(group.memberIdOf(AccountId.newId()).isEmpty());
    }

    @Test
    void anInvitationLinkAddsANewMemberOnce() {
        Group group = Group.create("Coloc", "EUR", "Alice", AccountId.newId());
        MemberId alice = group.getMemberships().get(0).getMemberId();
        Invitation invitation = group.invite(alice, null, NOW);
        AccountId ben = AccountId.newId();

        Membership joined = group.acceptInvitation(invitation.getCode(), ben, "Ben", NOW);

        assertEquals("Ben", joined.getDisplayName());
        assertEquals(Role.MEMBER, joined.getRole());
        assertEquals(joined.getMemberId(), group.memberIdOf(ben).orElseThrow());
        assertThrows(IllegalStateException.class,
                () -> group.acceptInvitation(invitation.getCode(), AccountId.newId(), "Chloe", NOW));
    }

    @Test
    void aGuestCanTakeOverTheirPlaceWithAnAccount() {
        Group group = Group.create("Coloc", "EUR", "Alice", AccountId.newId());
        MemberId alice = group.getMemberships().get(0).getMemberId();
        Membership benGuest = group.addMember("Ben");
        Invitation invitation = group.invite(alice, benGuest.getMemberId(), NOW);
        AccountId benAccount = AccountId.newId();

        Membership joined = group.acceptInvitation(invitation.getCode(), benAccount, "Benjamin", NOW);

        assertEquals(benGuest.getMemberId(), joined.getMemberId());
        assertEquals("Ben", joined.getDisplayName());
        assertTrue(joined.hasAccount());
        assertEquals(2, group.getMemberships().size());
    }

    @Test
    void expiredRevokedOrDuplicateJoinsAreRefused() {
        AccountId aliceAccount = AccountId.newId();
        Group group = Group.create("Coloc", "EUR", "Alice", aliceAccount);
        MemberId alice = group.getMemberships().get(0).getMemberId();

        Invitation expired = group.invite(alice, null, NOW);
        Instant later = NOW.plus(Invitation.VALIDITY).plus(Duration.ofMinutes(1));
        assertThrows(IllegalStateException.class,
                () -> group.acceptInvitation(expired.getCode(), AccountId.newId(), "Ben", later));

        Invitation revoked = group.invite(alice, null, NOW);
        group.revokeInvitation(alice, revoked.getCode());
        assertThrows(IllegalStateException.class,
                () -> group.acceptInvitation(revoked.getCode(), AccountId.newId(), "Ben", NOW));

        Invitation forAlice = group.invite(alice, null, NOW);
        assertThrows(IllegalStateException.class,
                () -> group.acceptInvitation(forAlice.getCode(), aliceAccount, "Alice", NOW));
    }

    @Test
    void aJoiningNameAlreadyTakenGetsANumber() {
        Group group = Group.create("Coloc", "EUR", "Alice", AccountId.newId());
        MemberId alice = group.getMemberships().get(0).getMemberId();
        Invitation invitation = group.invite(alice, null, NOW);

        Membership joined = group.acceptInvitation(invitation.getCode(), AccountId.newId(), "alice", NOW);

        assertEquals("alice (2)", joined.getDisplayName());
    }

    @Test
    void membersCanRenameThemselvesAndAdminsCanRenameAnyone() {
        Group group = Group.create("Coloc", "EUR", "Alice");
        MemberId alice = group.getMemberships().get(0).getMemberId();
        MemberId ben = group.addMember("Ben").getMemberId();
        MemberId chloe = group.addMember("Chloe").getMemberId();

        assertDoesNotThrow(() -> group.checkCanRename(ben, ben));
        assertDoesNotThrow(() -> group.checkCanRename(alice, chloe));
        assertThrows(NotAllowedException.class, () -> group.checkCanRename(ben, chloe));

        group.renameMember(ben, "Benjamin");
        assertEquals("Benjamin", group.getMembership(ben).getDisplayName());
        assertThrows(IllegalArgumentException.class, () -> group.renameMember(ben, "chloe"));
    }
}
