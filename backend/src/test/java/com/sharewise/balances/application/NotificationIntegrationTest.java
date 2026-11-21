package com.sharewise.balances.application;

import com.sharewise.balances.domain.NotificationType;
import com.sharewise.balances.domain.Settlement;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceEntity;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import com.sharewise.balances.infrastructure.persistence.NotificationEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class NotificationIntegrationTest {

    @Autowired SettlementService settlements;
    @Autowired NotificationService notifications;
    @Autowired ExpenseEventHandler expenses;
    @Autowired MemberBalanceRepository balances;

    @Test
    void cashDeclarationNotifiesTheCreditorThenConfirmationNotifiesTheDebtor() {
        String group = prepareBalances("100.00");

        Settlement cash = settlements.declare(group, "bob", "alice", new BigDecimal("40.00"));

        List<NotificationEntity> forAlice = notifications.list(group, "alice");
        assertEquals(1, forAlice.size());
        assertEquals(NotificationType.CASH_DECLARED, forAlice.get(0).getType());
        assertEquals("bob", forAlice.get(0).getOtherId());
        assertEquals(0, new BigDecimal("40.00").compareTo(forAlice.get(0).getAmount()));
        assertTrue(notifications.list(group, "bob").isEmpty());

        settlements.confirm(cash.getId(), "alice");

        assertEquals(NotificationType.CASH_CONFIRMED, notifications.list(group, "bob").get(0).getType());
    }

    @Test
    void rejectionNotifiesTheDebtor() {
        String group = prepareBalances("100.00");
        Settlement cash = settlements.declare(group, "bob", "alice", new BigDecimal("40.00"));

        settlements.reject(cash.getId(), "alice");

        assertEquals(NotificationType.CASH_REJECTED, notifications.list(group, "bob").get(0).getType());
    }

    @Test
    void cardPaymentNotifiesTheCreditor() {
        String group = prepareBalances("100.00");
        CardPayment card = CardPayment.of("Bob", "4242424242424242",
                String.format("12/%02d", (YearMonth.now().getYear() + 1) % 100), "123");

        settlements.payByCard("bob", group, "bob", "alice", new BigDecimal("25.00"), card);

        NotificationEntity n = notifications.list(group, "alice").get(0);
        assertEquals(NotificationType.CARD_PAID, n.getType());
        assertEquals("bob", n.getOtherId());
    }

    @Test
    void newExpenseNotifiesEveryMemberWhoseBalanceChanges() {
        String group = "notif-" + UUID.randomUUID();

        expenses.expenseRecorded(group, "e1", 1,
                Map.of("alice", new BigDecimal("80.00"), "bob", new BigDecimal("-80.00")));

        assertEquals(NotificationType.EXPENSE_ADDED, notifications.list(group, "alice").get(0).getType());
        assertEquals(0, new BigDecimal("-80.00").compareTo(notifications.list(group, "bob").get(0).getAmount()));
    }

    @Test
    void markReadAndMarkAllRead() {
        String group = prepareBalances("100.00");
        settlements.declare(group, "bob", "alice", new BigDecimal("10.00"));
        settlements.declare(group, "bob", "alice", new BigDecimal("20.00"));
        List<NotificationEntity> list = notifications.list(group, "alice");

        notifications.markRead(group, "alice", list.get(0).getId());
        assertTrue(notifications.list(group, "alice").stream().filter(NotificationEntity::isSeen).count() == 1);

        notifications.markAllRead(group, "alice");
        assertTrue(notifications.list(group, "alice").stream().allMatch(NotificationEntity::isSeen));
    }

    @Test
    void aMemberCannotReadSomeoneElsesNotification() {
        String group = prepareBalances("100.00");
        settlements.declare(group, "bob", "alice", new BigDecimal("10.00"));
        String id = notifications.list(group, "alice").get(0).getId();

        assertThrows(IllegalArgumentException.class, () -> notifications.markRead(group, "bob", id));
    }

    private String prepareBalances(String amount) {
        String group = "notif-" + UUID.randomUUID();
        BigDecimal value = new BigDecimal(amount);
        balances.save(new MemberBalanceEntity(group, "alice", value));
        balances.save(new MemberBalanceEntity(group, "bob", value.negate()));
        return group;
    }
}
