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
    @Test void newSettlementIsACashRepaymentWaitingForConfirmation() {
        Settlement s=new Settlement("g1","debtor","creditor",new BigDecimal("12.50"));
        assertEquals(Settlement.Method.CASH,s.getMethod());
        assertEquals(Settlement.Status.PENDING,s.getStatus());
    }
    @Test void cardPaymentIsConfirmedFromTheStart() {
        Settlement s=Settlement.paidByCard("g1","debtor","creditor",new BigDecimal("12.50"));
        assertEquals(Settlement.Method.CARD,s.getMethod());
        assertEquals(Settlement.Status.CONFIRMED,s.getStatus());
        assertThrows(IllegalStateException.class,()->s.confirm("creditor"));
    }
}
