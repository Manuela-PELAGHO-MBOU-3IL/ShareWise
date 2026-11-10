package com.sharewise.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdentifiersTest {

    @Test
    void newIdsAreUnique() {
        assertNotEquals(MemberId.newId(), MemberId.newId());
        assertNotEquals(GroupId.newId(), GroupId.newId());
    }

    @Test
    void sameValueMeansSameId() {
        assertEquals(MemberId.of("alice"), MemberId.of("alice"));
        assertEquals("alice", MemberId.of("alice").toString());
    }

    @Test
    void blankIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> MemberId.of(" "));
        assertThrows(IllegalArgumentException.class, () -> GroupId.of(""));
        assertThrows(NullPointerException.class, () -> GroupId.of(null));
    }
}
