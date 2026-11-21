package com.sharewise.balances.application;

import com.sharewise.balances.domain.Settlement;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryRepository;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceEntity;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import com.sharewise.balances.infrastructure.persistence.SettlementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CardSettlementIntegrationTest {

    @Autowired SettlementService settlementService;
    @Autowired MemberBalanceRepository balances;
    @Autowired SettlementRepository settlements;
    @Autowired LedgerEntryRepository entries;

    private static CardPayment card(String number) {
        return CardPayment.of("Bob Durand", number,
                String.format("12/%02d", (YearMonth.now().getYear() + 1) % 100), "123");
    }

    @Test
    void cardPaymentIsConfirmedImmediatelyAndUpdatesBalances() {
        String group = prepareBalances("100.00");

        Settlement settlement = settlementService.payByCard(
                "bob", group, "bob", "alice", new BigDecimal("40.00"), card("4242424242424242"));

        assertEquals(Settlement.Status.CONFIRMED, settlement.getStatus());
        assertEquals(Settlement.Method.CARD, settlement.getMethod());
        assertEquals(Settlement.Method.CARD, settlements.findById(settlement.getId()).orElseThrow().getMethod());
        assertBalance(group, "bob", "-60.00");
        assertBalance(group, "alice", "60.00");
        assertEquals(2, entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).size());
        assertTrue(settlementService.pending(group).isEmpty());
    }

    @Test
    void declinedCardLeavesBalancesAndSettlementsUntouched() {
        String group = prepareBalances("100.00");

        assertThrows(PaymentDeclinedException.class, () -> settlementService.payByCard(
                "bob", group, "bob", "alice", new BigDecimal("40.00"), card("4000000000000002")));

        assertBalance(group, "bob", "-100.00");
        assertBalance(group, "alice", "100.00");
        assertTrue(settlements.findByGroupIdOrderByIdAsc(group).isEmpty());
        assertTrue(entries.findByGroupIdOrderByEntryIndexAscIdAsc(group).isEmpty());
    }

    @Test
    void onlyTheDebtorCanPayByCard() {
        String group = prepareBalances("100.00");

        assertThrows(IllegalArgumentException.class, () -> settlementService.payByCard(
                "alice", group, "bob", "alice", new BigDecimal("40.00"), card("4242424242424242")));

        assertBalance(group, "bob", "-100.00");
    }

    @Test
    void cannotPayMoreThanWhatIsLeftAfterPendingCashRepayments() {
        String group = prepareBalances("100.00");
        settlementService.declare(group, "bob", "alice", new BigDecimal("70.00"));

        assertThrows(IllegalArgumentException.class, () -> settlementService.payByCard(
                "bob", group, "bob", "alice", new BigDecimal("31.00"), card("4242424242424242")));

        Settlement ok = settlementService.payByCard(
                "bob", group, "bob", "alice", new BigDecimal("30.00"), card("4242424242424242"));
        assertEquals(Settlement.Status.CONFIRMED, ok.getStatus());
        assertBalance(group, "bob", "-70.00");
    }

    @Test
    void cashRepaymentStaysPendingUntilTheCreditorConfirms() {
        String group = prepareBalances("100.00");

        Settlement cash = settlementService.declare(group, "bob", "alice", new BigDecimal("25.00"));

        assertEquals(Settlement.Method.CASH, cash.getMethod());
        assertEquals(Settlement.Status.PENDING, cash.getStatus());
        assertBalance(group, "bob", "-100.00");

        settlementService.confirm(cash.getId(), "alice");
        assertBalance(group, "bob", "-75.00");
    }

    @Test
    void cardPaymentCannotBeConfirmedOrRejectedAgain() {
        String group = prepareBalances("100.00");
        Settlement paid = settlementService.payByCard(
                "bob", group, "bob", "alice", new BigDecimal("40.00"), card("4242424242424242"));

        assertThrows(IllegalStateException.class, () -> settlementService.confirm(paid.getId(), "alice"));
        assertThrows(IllegalStateException.class, () -> settlementService.reject(paid.getId(), "alice"));
        assertBalance(group, "bob", "-60.00");
    }

    @Test
    void creditorCanConfirmCashReceivedDirectly() {
        String group = prepareBalances("100.00");

        Settlement cash = settlementService.receiveCash("alice", group, "bob", "alice", new BigDecimal("30.00"));

        assertEquals(Settlement.Status.CONFIRMED, cash.getStatus());
        assertEquals(Settlement.Method.CASH, cash.getMethod());
        assertBalance(group, "bob", "-70.00");
        assertBalance(group, "alice", "70.00");
        assertThrows(IllegalArgumentException.class,
                () -> settlementService.receiveCash("bob", group, "bob", "alice", new BigDecimal("10.00")));
    }

    @Test
    void historyListsEveryRepaymentWithItsStatus() {
        String group = prepareBalances("100.00");
        settlementService.declare(group, "bob", "alice", new BigDecimal("20.00"));
        settlementService.payByCard("bob", group, "bob", "alice", new BigDecimal("30.00"), card("4242424242424242"));

        var history = settlementService.history(group);

        assertEquals(2, history.size());
        assertTrue(history.stream().anyMatch(v -> v.settlement().getStatus() == Settlement.Status.PENDING));
        assertTrue(history.stream().anyMatch(v -> v.settlement().getMethod() == Settlement.Method.CARD));
    }

    private String prepareBalances(String amount) {
        String group = "card-it-" + UUID.randomUUID();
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
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Unexpected balance for " + member);
    }
}
