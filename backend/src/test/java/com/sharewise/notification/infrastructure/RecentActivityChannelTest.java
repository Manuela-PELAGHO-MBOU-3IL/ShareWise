package com.sharewise.notification.infrastructure;

import com.sharewise.notification.domain.ActivityRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecentActivityChannelTest {

    private static ActivityRecord record(String event, String group) {
        return new ActivityRecord(Instant.now(), event, group, Map.of());
    }

    @Test
    void returnsTheNewestFirstAndOnlyForTheRequestedGroup() {
        RecentActivityChannel channel = new RecentActivityChannel();
        channel.send(record("first", "g1"));
        channel.send(record("other-group", "g2"));
        channel.send(record("second", "g1"));

        List<ActivityRecord> recent = channel.recent("g1", 10);

        assertEquals(List.of("second", "first"), recent.stream().map(ActivityRecord::event).toList());
    }

    @Test
    void respectsTheLimitAndTheMemoryBound() {
        RecentActivityChannel channel = new RecentActivityChannel();
        for (int i = 0; i < RecentActivityChannel.CAPACITY + 50; i++) {
            channel.send(record("e" + i, "g1"));
        }
        assertEquals(3, channel.recent("g1", 3).size());
        assertEquals("e" + (RecentActivityChannel.CAPACITY + 49), channel.recent("g1", 1).get(0).event());
        assertEquals(200, channel.recent("g1", 100_000).size()); // hard cap per request
    }
}
