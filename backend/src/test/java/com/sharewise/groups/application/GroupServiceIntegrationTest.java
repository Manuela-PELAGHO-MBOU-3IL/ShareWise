package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.Role;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.groups.domain.event.MemberLeft;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test: starts Spring Boot with the H2 database and checks
 * persistence and published domain events.
 */
@SpringBootTest
@Transactional
@RecordApplicationEvents
class GroupServiceIntegrationTest {

    @Autowired
    GroupService service;

    @Autowired
    ApplicationEvents events;

    @Test
    void createdGroupIsSavedAndCanBeReadBack() {
        Group created = service.createGroup("Voyage Rome", "EUR", "Alice");

        Group loaded = service.getGroup(created.getId());

        assertEquals("Voyage Rome", loaded.getName());
        assertEquals(1, loaded.getMemberships().size());
        assertEquals(Role.ADMIN, loaded.getMemberships().get(0).getRole());
    }

    @Test
    void theCurrencyOfAGroupMustBeOneTheCurrencyModuleCanConvert() {
        assertEquals("USD", service.createGroup("Trip", "USD", "Alice").getCurrency().getCurrencyCode());

        // KRW is a valid ISO code but has no exchange rate; XXX is not a currency at all.
        assertThrows(IllegalArgumentException.class, () -> service.createGroup("Trip", "KRW", "Alice"));
        assertThrows(IllegalArgumentException.class, () -> service.createGroup("Trip", "XXX1", "Alice"));
        assertThrows(IllegalArgumentException.class, () -> service.createGroup("Trip", " ", "Alice"));
    }

    @Test
    void creatingAGroupPublishesGroupCreatedAndMemberJoined() {
        Group created = service.createGroup("Coloc", "EUR", "Alice");

        List<GroupCreated> groupEvents = events.stream(GroupCreated.class).toList();
        List<MemberJoined> memberEvents = events.stream(MemberJoined.class).toList();

        assertEquals(1, groupEvents.size());
        assertEquals(created.getId(), groupEvents.get(0).groupId());
        assertEquals(1, memberEvents.size());
        assertEquals("Alice", memberEvents.get(0).displayName());
    }

    @Test
    void addingAMemberSavesItAndPublishesMemberJoined() {
        Group created = service.createGroup("Coloc", "EUR", "Alice");

        Membership ben = service.addMember(created.getId(), "Ben");

        assertTrue(service.isMember(created.getId(), ben.getMemberId()));
        assertEquals(2, service.getGroup(created.getId()).getMemberships().size());
        assertTrue(events.stream(MemberJoined.class)
                .anyMatch(e -> e.memberId().equals(ben.getMemberId()) && e.displayName().equals("Ben")));
    }

    @Test
    void unknownGroupIsReported() {
        GroupId unknown = GroupId.newId();

        assertThrows(GroupNotFoundException.class, () -> service.getGroup(unknown));
        assertFalse(service.isMember(unknown, MemberId.newId()));
    }

    @Test
    void removingAMemberSavesItAndPublishesMemberLeft() {
        Group created = service.createGroup("Coloc", "EUR", "Alice");
        Membership ben = service.addMember(created.getId(), "Ben");

        service.removeMember(created.getId(), ben.getMemberId());

        assertFalse(service.isMember(created.getId(), ben.getMemberId()));
        assertTrue(events.stream(MemberLeft.class).anyMatch(e -> e.memberId().equals(ben.getMemberId())));
    }

    @Test
    void roleChangesAreSaved() {
        Group created = service.createGroup("Coloc", "EUR", "Alice");
        Membership ben = service.addMember(created.getId(), "Ben");

        service.changeRole(created.getId(), ben.getMemberId(), Role.ADMIN);

        Membership reloaded = service.getGroup(created.getId()).getMemberships().stream()
                .filter(m -> m.getMemberId().equals(ben.getMemberId()))
                .findFirst()
                .orElseThrow();
        assertEquals(Role.ADMIN, reloaded.getRole());
    }
}
