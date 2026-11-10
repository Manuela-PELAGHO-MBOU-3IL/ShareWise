package com.sharewise.balances.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GroupLedgerTest {

    @Test
    void appliesExpenseAndCalculatesMemberBalances() {
        GroupLedger ledger = new GroupLedger("group-1");

        ledger.applyExpense("expense-1", Map.of(
                "alice", new BigDecimal("60.00"),
                "ben", new BigDecimal("-30.00"),
                "chloe", new BigDecimal("-30.00")
        ));

        assertEquals(new BigDecimal("60.00"), ledger.getBalances().get("alice"));
        assertEquals(new BigDecimal("-30.00"), ledger.getBalances().get("ben"));
        assertEquals(new BigDecimal("-30.00"), ledger.getBalances().get("chloe"));
        assertEquals(1, ledger.getEntries().size());
    }

    @Test
    void refusesAnExpenseThatDoesNotBalanceToZero() {
        GroupLedger ledger = new GroupLedger("group-1");

        assertThrows(IllegalArgumentException.class, () ->
                ledger.applyExpense("expense-1", Map.of(
                        "alice", new BigDecimal("20.00"),
                        "ben", new BigDecimal("-10.00")
                ))
        );

        assertTrue(ledger.getBalances().isEmpty());
        assertTrue(ledger.getEntries().isEmpty());
    }

    @Test
    void refusesToApplyTheSameExpenseTwice() {
        GroupLedger ledger = new GroupLedger("group-1");

        Map<String, BigDecimal> amounts = Map.of(
                "alice", new BigDecimal("10.00"),
                "ben", new BigDecimal("-10.00")
        );

        ledger.applyExpense("expense-1", amounts);

        assertThrows(IllegalArgumentException.class,
                () -> ledger.applyExpense("expense-1", amounts));

        assertEquals(new BigDecimal("10.00"), ledger.getBalances().get("alice"));
        assertEquals(1, ledger.getEntries().size());
    }

    @Test
    void correctsAnExpenseAndKeepsTheHistory() {
        GroupLedger ledger = new GroupLedger("group-1");

        ledger.applyExpense("expense-1", Map.of(
                "alice", new BigDecimal("60.00"),
                "ben", new BigDecimal("-60.00")
        ));

        ledger.correctExpense("expense-1", Map.of(
                "alice", new BigDecimal("40.00"),
                "ben", new BigDecimal("-40.00")
        ));

        assertEquals(new BigDecimal("40.00"), ledger.getBalances().get("alice"));
        assertEquals(new BigDecimal("-40.00"), ledger.getBalances().get("ben"));
        assertEquals(3, ledger.getEntries().size());
    }

    @Test
    void deletesAnExpenseByReversingItsAmounts() {
        GroupLedger ledger = new GroupLedger("group-1");

        ledger.applyExpense("expense-1", Map.of(
                "alice", new BigDecimal("50.00"),
                "ben", new BigDecimal("-50.00")
        ));

        ledger.deleteExpense("expense-1");

        assertEquals(0, ledger.getBalances().get("alice").compareTo(BigDecimal.ZERO));
        assertEquals(0, ledger.getBalances().get("ben").compareTo(BigDecimal.ZERO));
        assertEquals(2, ledger.getEntries().size());
    }

    @Test
    void refusesToDeleteAnUnknownExpense() {
        GroupLedger ledger = new GroupLedger("group-1");

        assertThrows(IllegalArgumentException.class,
                () -> ledger.deleteExpense("unknown"));
    }
}