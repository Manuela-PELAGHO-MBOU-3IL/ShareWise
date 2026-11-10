
package com.sharewise.balances.application;

import com.sharewise.balances.domain.Settlement;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryEntity;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryRepository;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceEntity;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import com.sharewise.balances.infrastructure.persistence.SettlementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SettlementIntegrationTest {

    @Autowired
    SettlementService settlementService;

    @Autowired
    MemberBalanceRepository balances;

    @Autowired
    SettlementRepository settlements;

    @Autowired
    LedgerEntryRepository entries;

    @Test
    void declarationReservesAmountWithoutChangingBalances() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("60.00"));

        assertEquals(Settlement.Status.PENDING, settlement.getStatus());
        assertEquals(Settlement.Status.PENDING,
                settlements.findById(settlement.getId()).orElseThrow().getStatus());
        assertBalance(group, "bob", "-100.00");
        assertBalance(group, "alice", "100.00");
        assertTrue(entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).isEmpty());
    }

    @Test
    void creditorConfirmationUpdatesBalancesAndAppendsTwoLedgerEntries() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("40.00"));

        Settlement confirmed = settlementService.confirm(settlement.getId(), "alice");

        assertEquals(Settlement.Status.CONFIRMED, confirmed.getStatus());
        assertEquals(Settlement.Status.CONFIRMED,
                settlements.findById(settlement.getId()).orElseThrow().getStatus());
        assertBalance(group, "bob", "-60.00");
        assertBalance(group, "alice", "60.00");

        List<LedgerEntryEntity> ledger =
                entries.findByGroupIdOrderByEntryIndexAscIdAsc(group);

        assertEquals(2, ledger.size());
        assertEquals("bob", ledger.get(0).getMemberId());
        assertEquals(new BigDecimal("40.00"), ledger.get(0).getNetAmount());
        assertEquals("alice", ledger.get(1).getMemberId());
        assertEquals(new BigDecimal("-40.00"), ledger.get(1).getNetAmount());
        assertTrue(ledger.stream().allMatch(
                e -> "SETTLEMENT_CONFIRMED".equals(e.getType())));
    }

    @Test
    void rejectionDoesNotChangeBalancesAndReleasesReservation() {
        String group = prepareBalances("100.00");

        Settlement rejected = settlementService.declare(
                group, "bob", "alice", new BigDecimal("60.00"));

        settlementService.reject(rejected.getId(), "alice");

        assertEquals(Settlement.Status.REJECTED,
                settlements.findById(rejected.getId()).orElseThrow().getStatus());
        assertBalance(group, "bob", "-100.00");
        assertBalance(group, "alice", "100.00");
        assertTrue(entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).isEmpty());

        Settlement second = assertDoesNotThrow(() -> settlementService.declare(
                group, "bob", "alice", new BigDecimal("100.00")));

        assertEquals(Settlement.Status.PENDING, second.getStatus());
    }

    @Test
    void onlyCreditorCanConfirmOrRejectSettlement() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("30.00"));

        assertThrows(IllegalArgumentException.class,
                () -> settlementService.confirm(settlement.getId(), "bob"));
        assertThrows(IllegalArgumentException.class,
                () -> settlementService.reject(settlement.getId(), "bob"));

        assertEquals(Settlement.Status.PENDING,
                settlements.findById(settlement.getId()).orElseThrow().getStatus());
        assertBalance(group, "bob", "-100.00");
        assertBalance(group, "alice", "100.00");
    }

    @Test
    void cannotReserveMoreThanDebtorOrCreditorOutstandingBalance() {
        String group = prepareBalances("100.00");

        settlementService.declare(
                group, "bob", "alice", new BigDecimal("70.00"));

        assertThrows(IllegalArgumentException.class,
                () -> settlementService.declare(
                        group, "bob", "alice", new BigDecimal("31.00")));
    }

    @Test
    void confirmedSettlementCannotBeConfirmedTwice() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("25.00"));

        settlementService.confirm(settlement.getId(), "alice");

        assertThrows(IllegalStateException.class,
                () -> settlementService.confirm(settlement.getId(), "alice"));

        assertBalance(group, "bob", "-75.00");
        assertBalance(group, "alice", "75.00");
        assertEquals(2,
                entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).size());
    }

    // Nouveau test 1 : un règlement confirmé ne peut pas être rejeté.
    @Test
    void confirmedSettlementCannotBeRejected() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("40.00"));

        settlementService.confirm(settlement.getId(), "alice");

        assertThrows(IllegalStateException.class,
                () -> settlementService.reject(settlement.getId(), "alice"));

        assertEquals(Settlement.Status.CONFIRMED,
                settlements.findById(settlement.getId()).orElseThrow().getStatus());
    }

    // Nouveau test 2 : un règlement rejeté ne peut pas être confirmé.
    @Test
    void rejectedSettlementCannotBeConfirmed() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.declare(
                group, "bob", "alice", new BigDecimal("40.00"));

        settlementService.reject(settlement.getId(), "alice");

        assertThrows(IllegalStateException.class,
                () -> settlementService.confirm(settlement.getId(), "alice"));

        assertEquals(Settlement.Status.REJECTED,
                settlements.findById(settlement.getId()).orElseThrow().getStatus());
    }

    // Nouveau test 3 : un membre ne peut pas régler sa propre dette.
    @Test
    void debtorCannotSettleWithThemselves() {
        String group = prepareBalances("100.00");

        assertThrows(IllegalArgumentException.class,
                () -> settlementService.declare(
                        group, "bob", "bob", new BigDecimal("40.00")));

        assertTrue(settlements.findByGroupIdAndStatus(
                group, Settlement.Status.PENDING).isEmpty());
    }

    private String prepareBalances(String amount) {
        String group = "settlement-it-" + UUID.randomUUID();
        BigDecimal value = new BigDecimal(amount);

        balances.save(new MemberBalanceEntity(group, "alice", value));
        balances.save(new MemberBalanceEntity(group, "bob", value.negate()));

        return group;
    }

    private void assertBalance(String group, String member, String expected) {
        BigDecimal actual = balances.findByGroupId(group).stream()
                .filter(balance -> balance.getMemberId().equals(member))
                .map(MemberBalanceEntity::getAmount)
                .findFirst()
                .orElseThrow();

        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "Unexpected balance for " + member);
    }
}
