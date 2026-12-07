package com.sharewise.notification.application;

import com.sharewise.balances.domain.event.SettlementRejected;
import com.sharewise.notification.domain.ActivityRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * End to end inside the application: an event published by another module reaches the notification module.
 * No @Transactional on purpose: the listeners fire after commit (or immediately without a transaction).
 */
@SpringBootTest
class NotificationModuleIntegrationTest {

    @Autowired ApplicationEventPublisher events;
    @Autowired ActivityQuery activity;

    @Test
    void anEventFromAnotherModuleIsRecordedInTheGroupActivity() {
        String group = "group-" + UUID.randomUUID();

        events.publishEvent(new SettlementRejected("settlement-1", group));

        List<ActivityRecord> recent = activity.recent(group, 10);
        assertEquals(1, recent.size());
        assertEquals("settlement.rejected", recent.get(0).event());
        assertEquals("settlement-1", recent.get(0).details().get("settlementId"));
    }
}
