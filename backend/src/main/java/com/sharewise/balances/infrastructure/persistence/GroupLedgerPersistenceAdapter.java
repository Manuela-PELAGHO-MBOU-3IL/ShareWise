package com.sharewise.balances.infrastructure.persistence;

import com.sharewise.balances.domain.GroupLedger;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GroupLedgerPersistenceAdapter {
    private final GroupLedgerRepository ledgerRepository;
    private final MemberBalanceRepository balanceRepository;
    private final LedgerEntryRepository entryRepository;

    public GroupLedgerPersistenceAdapter(GroupLedgerRepository ledgerRepository,
            MemberBalanceRepository balanceRepository, LedgerEntryRepository entryRepository) {
        this.ledgerRepository=ledgerRepository;
        this.balanceRepository=balanceRepository;
        this.entryRepository=entryRepository;
    }

    @Transactional
    public void save(GroupLedger ledger) {
        String groupId=ledger.getGroupId();
        ledgerRepository.save(new GroupLedgerEntity(groupId));
        balanceRepository.deleteAll(balanceRepository.findByGroupId(groupId));
        ledger.getBalances().forEach((member,amount)->balanceRepository.save(new MemberBalanceEntity(groupId,member,amount)));

        int entryIndex=0;
        for (GroupLedger.LedgerEntry entry: ledger.getEntries()) {
            for (var amount: entry.netAmounts().entrySet()) {
                if (!entryRepository.existsByGroupIdAndEntryIndexAndMemberId(groupId,entryIndex,amount.getKey())) {
                    entryRepository.save(new LedgerEntryEntity(groupId,entryIndex,entry.expenseId(),amount.getKey(),amount.getValue(),entry.type()));
                }
            }
            entryIndex++;
        }
    }
}
