package com.sharewise.balances.application;

import com.sharewise.balances.domain.event.SettlementConfirmed;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryEntity;
import com.sharewise.balances.infrastructure.persistence.LedgerEntryRepository;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceEntity;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** Applies confirmed settlement events to the group's persisted ledger.
 * The listener is synchronous: it participates in the transaction that publishes the event.
 */
@Component
public class SettlementEventHandler {
    private final MemberBalanceRepository balances;
    private final LedgerEntryRepository entries;

    public SettlementEventHandler(MemberBalanceRepository balances, LedgerEntryRepository entries) {
        this.balances = balances;
        this.entries = entries;
    }

    @EventListener
    @Transactional
    public void onSettlementConfirmed(SettlementConfirmed event) {
        Map<String, MemberBalanceEntity> current = new HashMap<>();
        balances.findByGroupIdForUpdate(event.groupId()).forEach(b -> current.put(b.getMemberId(), b));

        MemberBalanceEntity debtor = current.get(event.debtorId());
        MemberBalanceEntity creditor = current.get(event.creditorId());
        if (debtor == null || creditor == null) {
            throw new IllegalStateException("Settlement participants must have ledger balances");
        }
        if (debtor.getAmount().signum() >= 0 || creditor.getAmount().signum() <= 0
                || event.amount().compareTo(debtor.getAmount().abs()) > 0
                || event.amount().compareTo(creditor.getAmount()) > 0) {
            throw new IllegalStateException("Confirmed settlement exceeds current outstanding balances");
        }

        debtor.updateAmount(debtor.getAmount().add(event.amount()));
        creditor.updateAmount(creditor.getAmount().subtract(event.amount()));
        balances.save(debtor);
        balances.save(creditor);

        int index = entries.findByGroupIdOrderByEntryIndexAscIdAsc(event.groupId()).stream()
                .mapToInt(LedgerEntryEntity::getEntryIndex).max().orElse(-1) + 1;
        entries.save(new LedgerEntryEntity(event.groupId(), index, event.id(), event.debtorId(),
                event.amount(), "SETTLEMENT_CONFIRMED"));
        entries.save(new LedgerEntryEntity(event.groupId(), index, event.id(), event.creditorId(),
                event.amount().negate(), "SETTLEMENT_CONFIRMED"));
    }
}
