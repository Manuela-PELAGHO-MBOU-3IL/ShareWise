package com.sharewise.balances.application;

import com.sharewise.balances.infrastructure.persistence.ExpenseBalanceStateRepository;
import com.sharewise.balances.infrastructure.persistence.ExpenseContributionRepository;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryRepository;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BalanceEventIntegrationTest {

    @Autowired
    ExpenseEventHandler handler;

    @Autowired
    BalanceService balanceService;

    @Autowired
    MemberBalanceRepository balances;

    @Autowired
    LedgerEntryRepository entries;

    @Autowired
    ExpenseBalanceStateRepository states;

    @Autowired
    ExpenseContributionRepository contributions;

    @Test
    void recordsExpenseAndIgnoresDuplicateOrStaleVersions() {
        String group = "integration-" + UUID.randomUUID();

        handler.expenseRecorded(group, "expense-1", 1, amounts("80.00"));
        handler.expenseRecorded(group, "expense-1", 1, amounts("80.00"));
        handler.expenseRecorded(group, "expense-1", 0, amounts("80.00"));

        assertEquals(
                new BigDecimal("80.00"),
                balanceService.getBalances(group).get("alice")
        );

        assertEquals(
                new BigDecimal("-80.00"),
                balanceService.getBalances(group).get("bob")
        );

        assertEquals(
                2,
                entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).size()
        );
    }

    @Test
    void correctionReversesOldContributionAndAppliesNewOne() {
        String group = "integration-" + UUID.randomUUID();

        handler.expenseRecorded(group, "expense-2", 1, amounts("80.00"));
        handler.expenseCorrected(group, "expense-2", 2, amounts("45.00"));

        assertEquals(
                new BigDecimal("45.00"),
                balanceService.getBalances(group).get("alice")
        );

        assertEquals(
                new BigDecimal("-45.00"),
                balanceService.getBalances(group).get("bob")
        );

        assertEquals(
                6,
                entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).size()
        );
    }

    @Test
    void deletionReversesContributionAndIsIdempotent() {
        String group = "integration-" + UUID.randomUUID();

        handler.expenseRecorded(group, "expense-3", 1, amounts("25.00"));
        handler.expenseDeleted(group, "expense-3", 2);
        handler.expenseDeleted(group, "expense-3", 2);

        assertEquals(
                0,
                balanceService.getBalances(group).get("alice")
                        .compareTo(BigDecimal.ZERO)
        );

        assertEquals(
                0,
                balanceService.getBalances(group).get("bob")
                        .compareTo(BigDecimal.ZERO)
        );

        assertTrue(
                contributions.findByGroupIdAndExpenseId(group, "expense-3").isEmpty()
        );

        assertFalse(
                states.findById(group + "::expense-3")
                        .orElseThrow()
                        .isActive()
        );
    }

    @Test
    void deletedExpenseCannotBeRecordedAgain() {
        String group = "integration-" + UUID.randomUUID();

        handler.expenseRecorded(group, "expense-4", 1, amounts("25.00"));
        handler.expenseDeleted(group, "expense-4", 2);

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.expenseRecorded(
                        group,
                        "expense-4",
                        3,
                        amounts("25.00")
                )
        );

        assertEquals(
                0,
                balanceService.getBalances(group).get("alice")
                        .compareTo(BigDecimal.ZERO)
        );
    }

    private Map<String, BigDecimal> amounts(String value) {
        BigDecimal amount = new BigDecimal(value);

        return Map.of(
                "alice", amount,
                "bob", amount.negate()
        );
    }
}