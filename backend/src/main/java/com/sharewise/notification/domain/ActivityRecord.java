package com.sharewise.notification.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One thing that happened in the application, as the notification module sees it.
 * "event" is a stable name such as "expense.recorded"; "details" only holds plain values
 * (text, numbers), never domain objects of another module.
 */
public record ActivityRecord(Instant timestamp, String event, String groupId, Map<String, Object> details) {

    public ActivityRecord {
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        Objects.requireNonNull(event, "event must not be null");
        details = Collections.unmodifiableMap(new LinkedHashMap<>(details == null ? Map.of() : details));
    }
}
