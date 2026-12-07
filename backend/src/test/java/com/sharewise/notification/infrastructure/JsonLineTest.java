package com.sharewise.notification.infrastructure;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonLineTest {

    @Test
    void writesObjectsNumbersBooleansListsAndNull() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("a", "x");
        map.put("n", 3);
        map.put("amount", new BigDecimal("90.00"));
        map.put("ok", true);
        map.put("none", null);
        map.put("list", List.of(1, "b"));
        assertEquals("{\"a\":\"x\",\"n\":3,\"amount\":90.00,\"ok\":true,\"none\":null,\"list\":[1,\"b\"]}",
                JsonLine.write(map));
    }

    @Test
    void escapesQuotesBackslashesAndControlCharacters() {
        assertEquals("\"say \\\"hi\\\"\\\\\\n\\t\\u0001\"", JsonLine.write("say \"hi\"\\\n\t\u0001"));
    }

    @Test
    void keepsAccentsAndEmojisAsTheyAre() {
        assertEquals("\"Café à Milan \uD83C\uDF55\"", JsonLine.write("Café à Milan \uD83C\uDF55"));
    }

    @Test
    void nonFiniteNumbersBecomeNull() {
        assertEquals("null", JsonLine.write(Double.NaN));
    }
}
