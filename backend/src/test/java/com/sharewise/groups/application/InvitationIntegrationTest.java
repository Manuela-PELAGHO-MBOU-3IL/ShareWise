package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Invitation;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.shared.AccountId;
import com.sharewise.shared.MemberId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the invitation flow with the database: create a link, find the group by its code, accept it.
 */
@SpringBootTest
@Transactional
@RecordApplicationEvents
class InvitationIntegrationTest {

    @Autowired
    GroupService service;

    @Autowired
    ApplicationEvents events;

    @Test
    void acceptingAnInvitationAddsTheAccountAndPublishesMemberJoined() {
        AccountId alice = AccountId.newId();
        Group group = service.createGroup("Trip", "EUR", "Alice", alice);
        MemberId aliceMember = service.memberIdOf(group.getId(), alice);
        Invitation invitation = service.invite(group.getId(), aliceMember, null);

        AccountId ben = AccountId.newId();
        service.acceptInvitation(invitation.getCode(), ben, "Ben");

        MemberId benMember = service.memberIdOf(group.getId(), ben);
        assertTrue(service.isMember(group.getId(), benMember));
        assertTrue(events.stream(MemberJoined.class).anyMatch(e -> e.memberId().equals(benMember)));
        assertEquals(2, service.listGroupsOf(ben).get(0).getMemberships().size());
    }

    @Test
    void aGuestTakingOverTheirPlaceKeepsTheirMemberId() {
        AccountId alice = AccountId.newId();
        Group group = service.createGroup("Trip", "EUR", "Alice", alice);
        MemberId aliceMember = service.memberIdOf(group.getId(), alice);
        Membership benGuest = service.addMember(group.getId(), aliceMember, "Ben");
        Invitation invitation = service.invite(group.getId(), aliceMember, benGuest.getMemberId());
        long joinedBefore = events.stream(MemberJoined.class).count();

        AccountId ben = AccountId.newId();
        service.acceptInvitation(invitation.getCode(), ben, "Benjamin");

        assertEquals(benGuest.getMemberId(), service.memberIdOf(group.getId(), ben));
        assertEquals(joinedBefore, events.stream(MemberJoined.class).count());
    }

    @Test
    void groupsAreListedOnlyForTheirMembers() {
        AccountId alice = AccountId.newId();
        service.createGroup("Trip", "EUR", "Alice", alice);

        assertEquals(1, service.listGroupsOf(alice).size());
        assertTrue(service.listGroupsOf(AccountId.newId()).isEmpty());
        assertThrows(InvitationNotFoundException.class, () -> service.findGroupByInvitation("unknown-code"));
    }
}
