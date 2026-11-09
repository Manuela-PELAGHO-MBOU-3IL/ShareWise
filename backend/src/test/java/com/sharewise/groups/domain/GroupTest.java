package com.sharewise.groups.domain;

import org.junit.jupiter.api.Test;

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
}
