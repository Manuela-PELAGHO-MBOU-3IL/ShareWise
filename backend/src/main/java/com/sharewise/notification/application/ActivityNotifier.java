package com.sharewise.notification.application;

import com.sharewise.balances.domain.event.SettlementConfirmed;
import com.sharewise.balances.domain.event.SettlementDeclared;
import com.sharewise.balances.domain.event.SettlementRejected;
import com.sharewise.expenses.domain.event.ExpenseCorrected;
import com.sharewise.expenses.domain.event.ExpenseDeleted;
import com.sharewise.expenses.domain.event.ExpenseRecorded;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.groups.domain.event.MemberLeft;
import com.sharewise.groups.domain.event.MemberRenamed;
import com.sharewise.notification.application.port.out.ActivityChannel;
import com.sharewise.notification.domain.ActivityRecord;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Listens to the domain events of the other modules and hands one ActivityRecord per event to every channel.
 *
 * - The module only READS events (it publishes nothing and nobody depends on it).
 * - Listeners run AFTER the transaction commits: a rolled-back action leaves no trace, and a failing
 *   channel can never break the business action that caused the event.
 * - fallbackExecution = true: an event published outside any transaction is still delivered.
 */
@Component
public class ActivityNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(ActivityNotifier.class);

    private final List<ActivityChannel> channels;

    public ActivityNotifier(List<ActivityChannel> channels) {
        this.channels = channels;
    }

    // ---------- groups ----------

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(GroupCreated e) {
        Map<String, Object> d = details();
        d.put("name", e.name());
        d.put("currency", e.currency());
        dispatch("group.created", e.groupId().value(), d);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(MemberJoined e) {
        Map<String, Object> d = details();
        d.put("memberId", e.memberId().value());
        d.put("displayName", e.displayName());
        dispatch("member.joined", e.groupId().value(), d);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(MemberLeft e) {
        Map<String, Object> d = details();
        d.put("memberId", e.memberId().value());
        dispatch("member.left", e.groupId().value(), d);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(MemberRenamed e) {
        Map<String, Object> d = details();
        d.put("memberId", e.memberId().value());
        d.put("displayName", e.displayName());
        dispatch("member.renamed", e.groupId().value(), d);
    }

    // ---------- expenses ----------

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(ExpenseRecorded e) {
        dispatch("expense.recorded", e.groupId().value(), expenseDetails(e.expenseId().value(), e.version(), e.netAmounts()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(ExpenseCorrected e) {
        dispatch("expense.corrected", e.groupId().value(), expenseDetails(e.expenseId().value(), e.version(), e.netAmounts()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(ExpenseDeleted e) {
        Map<String, Object> d = details();
        d.put("expenseId", e.expenseId().value());
        d.put("version", e.version());
        dispatch("expense.deleted", e.groupId().value(), d);
    }

    // ---------- balances ----------

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(SettlementDeclared e) {
        dispatch("settlement.declared", e.groupId(), settlementDetails(e.id(), e.debtorId(), e.creditorId(), e.amount()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(SettlementConfirmed e) {
        dispatch("settlement.confirmed", e.groupId(), settlementDetails(e.id(), e.debtorId(), e.creditorId(), e.amount()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(SettlementRejected e) {
        Map<String, Object> d = details();
        d.put("settlementId", e.id());
        dispatch("settlement.rejected", e.groupId(), d);
    }

    // ---------- helpers ----------

    private static Map<String, Object> details() {
        return new LinkedHashMap<>();
    }

    // Total moved by the expense = sum of what members are owed; the sum of all net amounts is always 0.
    private static Map<String, Object> expenseDetails(String expenseId, long version, Map<MemberId, Money> netAmounts) {
        Map<String, Object> d = details();
        d.put("expenseId", expenseId);
        d.put("version", version);
        d.put("memberCount", netAmounts.size());
        BigDecimal total = BigDecimal.ZERO;
        String currency = null;
        for (Money m : netAmounts.values()) {
            currency = m.currency().getCurrencyCode();
            if (m.isPositive()) {
                total = total.add(m.amount());
            }
        }
        d.put("amount", total);
        if (currency != null) {
            d.put("currency", currency);
        }
        return d;
    }

    private static Map<String, Object> settlementDetails(String id, String debtorId, String creditorId, BigDecimal amount) {
        Map<String, Object> d = details();
        d.put("settlementId", id);
        d.put("debtorId", debtorId);
        d.put("creditorId", creditorId);
        d.put("amount", amount);
        return d;
    }

    private void dispatch(String event, String groupId, Map<String, Object> details) {
        ActivityRecord record = new ActivityRecord(Instant.now(), event, groupId, details);
        for (ActivityChannel channel : channels) {
            try {
                channel.send(record);
            } catch (RuntimeException ex) {
                // A broken channel must never break the others, nor the action that caused the event.
                LOG.warn("Activity channel {} failed for event {}", channel.getClass().getSimpleName(), event, ex);
            }
        }
    }
}
