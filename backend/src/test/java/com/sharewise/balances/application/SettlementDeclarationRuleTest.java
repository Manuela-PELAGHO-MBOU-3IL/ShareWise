package com.sharewise.balances.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SettlementDeclarationRuleTest {

    @Autowired
    SettlementService service;

    @Test
    void onlyTheDebtorCanDeclareARepayment() {
        assertThrows(IllegalArgumentException.class,
                () -> service.declareAs("alice", "group-1", "bob", "alice", new BigDecimal("10.00")));
        assertTrue(service.pending("group-1").isEmpty());
    }
}
