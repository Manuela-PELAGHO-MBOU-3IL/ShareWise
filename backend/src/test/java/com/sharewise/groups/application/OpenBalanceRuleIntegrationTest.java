package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the "settle up before leaving" rule with a fake implementation of the
 * MemberBalanceChecker port, standing in for the balances module.
 */
@SpringBootTest
@Transactional
@Import(OpenBalanceRuleIntegrationTest.FakeBalancesConfig.class)
class OpenBalanceRuleIntegrationTest {

    @Autowired
    GroupService service;

    @Autowired
    FakeBalanceChecker balances;

    @Test
    void aMemberWithAnOpenBalanceCannotBeRemoved() {
        Group created = service.createGroup("Trip", "EUR", "Alice");
        Membership ben = service.addMember(created.getId(), "Ben");
        balances.membersWithOpenBalance.add(ben.getMemberId());

        assertThrows(IllegalStateException.class, () -> service.removeMember(created.getId(), ben.getMemberId()));
        assertTrue(service.isMember(created.getId(), ben.getMemberId()));
    }

    @Test
    void aMemberWithASettledBalanceCanBeRemoved() {
        Group created = service.createGroup("Trip", "EUR", "Alice");
        Membership chloe = service.addMember(created.getId(), "Chloe");

        service.removeMember(created.getId(), chloe.getMemberId());

        assertFalse(service.isMember(created.getId(), chloe.getMemberId()));
    }

    static class FakeBalanceChecker implements MemberBalanceChecker {
        final Set<MemberId> membersWithOpenBalance = new HashSet<>();

        @Override
        public boolean hasOpenBalance(GroupId groupId, MemberId memberId) {
            return membersWithOpenBalance.contains(memberId);
        }
    }

    @TestConfiguration
    static class FakeBalancesConfig {
        @Bean
        FakeBalanceChecker fakeBalanceChecker() {
            return new FakeBalanceChecker();
        }
    }
}
