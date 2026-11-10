package com.sharewise.balances.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DebtSimplifierTest {
    @Test void simplifiesThreeMembersIntoTwoTransfers() {
        var transfers=DebtSimplifier.simplify(Map.of(
                "alice",new BigDecimal("60.00"),
                "ben",new BigDecimal("-30.00"),
                "chloe",new BigDecimal("-30.00")));
        assertEquals(2,transfers.size());
        assertEquals(new BigDecimal("30.00"),transfers.get(0).amount());
        assertEquals(new BigDecimal("30.00"),transfers.get(1).amount());
    }
    @Test void rejectsBalancesThatDoNotSumToZero() {
        assertThrows(IllegalArgumentException.class,()->DebtSimplifier.simplify(Map.of("alice",new BigDecimal("10.00"))));
    }
    @Test void returnsNoTransfersForSettledGroup() {
        assertTrue(DebtSimplifier.simplify(Map.of("alice",BigDecimal.ZERO,"ben",BigDecimal.ZERO)).isEmpty());
    }
}
