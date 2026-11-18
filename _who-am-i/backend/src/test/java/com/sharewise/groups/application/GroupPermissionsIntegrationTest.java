package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.NotAllowedException;
import com.sharewise.groups.domain.Role;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks that the member-management use cases respect the permissions of the acting member.
 */
@SpringBootTest
@Transactional
class GroupPermissionsIntegrationTest {

    @Autowired
    GroupService service;

    GroupId groupId;
    MemberId alice;
    MemberId ben;
    MemberId chloe;

    @BeforeEach
    void createGroup() {
        Group group = service.createGroup("Trip", "EUR", "Alice");
        groupId = group.getId();
        alice = group.getMemberships().get(0).getMemberId();
        ben = service.addMember(groupId, alice, "Ben").getMemberId();
        chloe = service.addMember(groupId, ben, "Chloe").getMemberId();
    }

    @Test
    void aSimpleMemberCannotChangeRolesOrRemoveOthers() {
        assertThrows(NotAllowedException.class, () -> service.changeRole(groupId, ben, chloe, Role.ADMIN));
        assertThrows(NotAllowedException.class, () -> service.removeMember(groupId, ben, chloe));

        assertTrue(service.isMember(groupId, chloe));
        assertEquals(Role.MEMBER, roleOf(chloe));
    }

    @Test
    void anAdminCanManageMembers() {
        service.changeRole(groupId, alice, ben, Role.ADMIN);
        service.removeMember(groupId, alice, chloe);

        assertEquals(Role.ADMIN, roleOf(ben));
        assertFalse(service.isMember(groupId, chloe));
    }

    @Test
    void aMemberCanLeaveTheGroup() {
        service.removeMember(groupId, chloe, chloe);

        assertFalse(service.isMember(groupId, chloe));
    }

    @Test
    void someoneOutsideTheGroupCannotAddMembers() {
        assertThrows(NotAllowedException.class, () -> service.addMember(groupId, MemberId.newId(), "Dan"));
    }

    private Role roleOf(MemberId memberId) {
        return service.getGroup(groupId).getMemberships().stream()
                .filter(m -> m.getMemberId().equals(memberId))
                .findFirst()
                .orElseThrow()
                .getRole();
    }
}
