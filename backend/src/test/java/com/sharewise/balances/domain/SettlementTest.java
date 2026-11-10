package com.sharewise.balances.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class SettlementTest {
    @Test void creditorCanConfirmPendingSettlement() {
        Settlement s=new Settlement("g1","debtor","creditor",new BigDecimal("12.50"));
        s.confirm("creditor");
        assertEquals(Settlement.Status.CONFIRMED,s.getStatus());
    }
    @Test void debtorCannotConfirmSettlement() {
        Settlement s=new Settlement("g1","debtor","creditor",new BigDecimal("12.50"));
        assertThrows(IllegalArgumentException.class,()->s.confirm("debtor"));
    }
    @Test void settlementCannotBeDecidedTwice() {
        Settlement s=new Settlement("g1","debtor","creditor",new BigDecimal("12.50"));
        s.reject("creditor");
        assertThrows(IllegalStateException.class,()->s.confirm("creditor"));
    }
}
