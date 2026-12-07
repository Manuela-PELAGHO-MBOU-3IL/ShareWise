package com.sharewise.notification.infrastructure;

import com.sharewise.notification.application.ActivityQuery;
import com.sharewise.notification.application.port.out.ActivityChannel;
import com.sharewise.notification.domain.ActivityRecord;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Keeps the latest activity in memory (bounded), so the "Group activity" panel of the frontend has
 * something to show. It is a convenience, not a source of truth: the history is lost at restart
 * (the JSON log on stdout is the durable trace).
 */
@Component
public class RecentActivityChannel implements ActivityChannel, ActivityQuery {

    static final int CAPACITY = 1000;

    private final ArrayDeque<ActivityRecord> records = new ArrayDeque<>();

    @Override
    public synchronized void send(ActivityRecord record) {
        records.addFirst(record); // newest first
        while (records.size() > CAPACITY) {
            records.removeLast();
        }
    }

    @Override
    public synchronized List<ActivityRecord> recent(String groupId, int limit) {
        int max = Math.max(1, Math.min(limit, 200));
        List<ActivityRecord> result = new ArrayList<>();
        Iterator<ActivityRecord> it = records.iterator();
        while (it.hasNext() && result.size() < max) {
            ActivityRecord r = it.next();
            if (Objects.equals(r.groupId(), groupId)) {
                result.add(r);
            }
        }
        return result;
    }
}
