package com.sharewise.balances.application;

import com.sharewise.balances.domain.Settlement;
import com.sharewise.balances.domain.event.SettlementConfirmed;
import com.sharewise.balances.domain.event.SettlementDeclared;
import com.sharewise.balances.domain.event.SettlementRejected;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceEntity;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import com.sharewise.balances.infrastructure.persistence.SettlementEntity;
import com.sharewise.balances.infrastructure.persistence.SettlementRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SettlementService {
    private final SettlementRepository settlements;
    private final MemberBalanceRepository balances;
    private final ApplicationEventPublisher events;

    public SettlementService(SettlementRepository settlements, MemberBalanceRepository balances,
                             ApplicationEventPublisher events) {
        this.settlements = settlements;
        this.balances = balances;
        this.events = events;
    }

    @Transactional
    public Settlement declare(String groupId, String debtorId, String creditorId, BigDecimal amount) {
        validateIds(groupId, debtorId, creditorId);
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Settlement amount must be positive");

        Map<String, MemberBalanceEntity> current = lockBalances(groupId);
        MemberBalanceEntity debtor = current.get(debtorId);
        MemberBalanceEntity creditor = current.get(creditorId);
        if (debtor == null || creditor == null || debtor.getAmount().signum() >= 0 || creditor.getAmount().signum() <= 0) {
            throw new IllegalArgumentException("Settlement parties do not match the group's balances");
        }

        BigDecimal reservedByDebtor = BigDecimal.ZERO;
        BigDecimal reservedForCreditor = BigDecimal.ZERO;
        for (SettlementEntity pending : settlements.findByGroupIdAndStatus(groupId, Settlement.Status.PENDING)) {
            if (pending.getDebtorId().equals(debtorId)) reservedByDebtor = reservedByDebtor.add(pending.getAmount());
            if (pending.getCreditorId().equals(creditorId)) reservedForCreditor = reservedForCreditor.add(pending.getAmount());
        }
        BigDecimal debtorAvailable = debtor.getAmount().abs().subtract(reservedByDebtor);
        BigDecimal creditorAvailable = creditor.getAmount().subtract(reservedForCreditor);
        if (amount.compareTo(debtorAvailable) > 0 || amount.compareTo(creditorAvailable) > 0) {
            throw new IllegalArgumentException("Settlement amount exceeds the unreserved outstanding balance");
        }

        Settlement settlement = new Settlement(groupId, debtorId, creditorId, amount);
        settlements.save(new SettlementEntity(settlement));
        events.publishEvent(new SettlementDeclared(settlement.getId(), groupId, debtorId, creditorId, amount));
        return settlement;
    }

    // Only the member who owes the money can declare that they paid it.
    @Transactional
    public Settlement declareAs(String actorId, String groupId, String debtorId, String creditorId, BigDecimal amount) {
        if (actorId == null || !actorId.equals(debtorId)) {
            throw new IllegalArgumentException("Only the member who owes the money can declare this repayment");
        }
        return declare(groupId, debtorId, creditorId, amount);
    }

    // Repayments declared but not yet confirmed or rejected by the creditor.
    @Transactional(readOnly = true)
    public List<Settlement> pending(String groupId) {
        return settlements.findByGroupIdAndStatus(groupId, Settlement.Status.PENDING).stream()
                .map(SettlementEntity::toDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public Settlement get(String id) {
        return settlements.findById(id)
                .map(SettlementEntity::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Settlement not found: " + id));
    }

    @Transactional
    public Settlement confirm(String id, String actorId) {
        SettlementEntity entity = settlements.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Settlement not found: " + id));
        Settlement settlement = entity.toDomain();
        settlement.confirm(actorId);
        entity.updateStatus(settlement.getStatus());
        events.publishEvent(new SettlementConfirmed(settlement.getId(), settlement.getGroupId(),
                settlement.getDebtorId(), settlement.getCreditorId(), settlement.getAmount()));
        return settlement;
    }

    @Transactional
    public Settlement reject(String id, String actorId) {
        SettlementEntity entity = settlements.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Settlement not found: " + id));
        Settlement settlement = entity.toDomain();
        settlement.reject(actorId);
        entity.updateStatus(settlement.getStatus());
        events.publishEvent(new SettlementRejected(settlement.getId(), settlement.getGroupId()));
        return settlement;
    }

    private Map<String, MemberBalanceEntity> lockBalances(String groupId) {
        Map<String, MemberBalanceEntity> result = new HashMap<>();
        balances.findByGroupIdForUpdate(groupId).forEach(b -> result.put(b.getMemberId(), b));
        return result;
    }

    private void validateIds(String groupId, String debtorId, String creditorId) {
        if (groupId == null || groupId.isBlank() || debtorId == null || debtorId.isBlank()
                || creditorId == null || creditorId.isBlank() || debtorId.equals(creditorId)) {
            throw new IllegalArgumentException("Valid group, debtor and distinct creditor IDs are required");
        }
    }
}
