package com.sharewise.notification.infrastructure;

import com.sharewise.notification.application.port.out.ActivityChannel;
import com.sharewise.notification.domain.ActivityRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes every activity as ONE JSON line on standard output.
 * Twelve-Factor, factor XI (logs): the application never manages log files; it writes an event
 * stream to stdout and the platform (docker logs, Loki, ELK...) collects it.
 *
 * Example:
 * {"timestamp":"2026-12-07T10:15:30Z","level":"INFO","service":"sharewise-backend","module":"notification",
 *  "event":"expense.recorded","groupId":"...","details":{"expenseId":"...","amount":90.00,"currency":"EUR"}}
 */
@Component
public class StdoutJsonChannel implements ActivityChannel {

    private final String service;

    public StdoutJsonChannel(@Value("${spring.application.name:sharewise-backend}") String service) {
        this.service = service;
    }

    @Override
    public void send(ActivityRecord record) {
        // System.out is read at each call (not stored), so it can be redirected, e.g. in tests.
        System.out.println(toJson(record));
    }

    String toJson(ActivityRecord record) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("timestamp", record.timestamp().toString());
        line.put("level", "INFO");
        line.put("service", service);
        line.put("module", "notification");
        line.put("event", record.event());
        line.put("groupId", record.groupId());
        line.put("details", record.details());
        return JsonLine.write(line);
    }
}
