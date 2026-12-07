package com.sharewise.notification.application;

import com.sharewise.balances.domain.event.SettlementConfirmed;
import com.sharewise.balances.domain.event.SettlementRejected;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.expenses.domain.event.ExpenseRecorded;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.notification.application.port.out.ActivityChannel;
import com.sharewise.notification.domain.ActivityRecord;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ActivityNotifierTest {

    private final List<ActivityRecord> received = new ArrayList<>();
    private final ActivityNotifier notifier = new ActivityNotifier(List.of(received::add));

    @Test
    void groupCreatedBecomesAGroupCreatedActivity() {
        notifier.on(new GroupCreated(GroupId.of("g1"), "Trip Milan", "EUR"));

        ActivityRecord r = received.get(0);
        assertEquals("group.created", r.event());
        assertEquals("g1", r.groupId());
        assertEquals("Trip Milan", r.details().get("name"));
        assertEquals("EUR", r.details().get("currency"));
    }

    @Test
    void memberJoinedKeepsOnlyPlainValues() {
        notifier.on(new MemberJoined(GroupId.of("g1"), MemberId.of("alice"), "Alice"));

        ActivityRecord r = received.get(0);
        assertEquals("member.joined", r.event());
        assertEquals("alice", r.details().get("memberId"));
        assertEquals("Alice", r.details().get("displayName"));
    }

    @Test
    void expenseRecordedSumsWhatMembersAreOwed() {
        // Alice paid 90.00 for three: she is owed 60.00, Bob and Carol owe 30.00 each.
        notifier.on(new ExpenseRecorded(ExpenseId.of("e1"), GroupId.of("g1"), 1L, Map.of(
                MemberId.of("alice"), Money.of("60.00", "EUR"),
                MemberId.of("bob"), Money.of("-30.00", "EUR"),
                MemberId.of("carol"), Money.of("-30.00", "EUR"))));

        ActivityRecord r = received.get(0);
        assertEquals("expense.recorded", r.event());
        assertEquals("e1", r.details().get("expenseId"));
        assertEquals(3, r.details().get("memberCount"));
        assertEquals(0, new BigDecimal("60.00").compareTo((BigDecimal) r.details().get("amount")));
        assertEquals("EUR", r.details().get("currency"));
    }

    @Test
    void settlementEventsAreTranslatedToo() {
        notifier.on(new SettlementConfirmed("s1", "g1", "bob", "alice", new BigDecimal("40.00")));
        notifier.on(new SettlementRejected("s2", "g1"));

        assertEquals("settlement.confirmed", received.get(0).event());
        assertEquals("bob", received.get(0).details().get("debtorId"));
        assertEquals("settlement.rejected", received.get(1).event());
        assertEquals("s2", received.get(1).details().get("settlementId"));
    }

    @Test
    void aFailingChannelDoesNotStopTheOthersNorTheCaller() {
        ActivityChannel broken = r -> { throw new IllegalStateException("disk full"); };
        ActivityNotifier tolerant = new ActivityNotifier(List.of(broken, received::add));

        assertDoesNotThrow(() -> tolerant.on(new GroupCreated(GroupId.of("g1"), "Trip", "EUR")));

        assertEquals(1, received.size());
    }
}
