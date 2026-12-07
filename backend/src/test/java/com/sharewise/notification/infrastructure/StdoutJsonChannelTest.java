package com.sharewise.notification.infrastructure;

import com.sharewise.notification.domain.ActivityRecord;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StdoutJsonChannelTest {

    @Test
    void writesExactlyOneJsonLineOnStandardOutput() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("name", "Trip \"Milan\"");
        ActivityRecord record = new ActivityRecord(Instant.parse("2026-12-07T10:15:30Z"), "group.created", "g1", details);

        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            new StdoutJsonChannel("sharewise-backend").send(record);
        } finally {
            System.setOut(original);
        }

        String output = captured.toString(StandardCharsets.UTF_8);
        assertEquals(1L, output.lines().count());
        assertEquals("{\"timestamp\":\"2026-12-07T10:15:30Z\",\"level\":\"INFO\",\"service\":\"sharewise-backend\","
                + "\"module\":\"notification\",\"event\":\"group.created\",\"groupId\":\"g1\","
                + "\"details\":{\"name\":\"Trip \\\"Milan\\\"\"}}", output.strip());
    }
}
