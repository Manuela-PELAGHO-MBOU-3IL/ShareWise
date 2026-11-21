package com.sharewise.balances.application;

import com.sharewise.balances.domain.NotificationType;
import com.sharewise.balances.infrastructure.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

/** Applies versioned expense events to the persisted group balances. */
@Service
public class ExpenseEventHandler {
    private final ExpenseBalanceStateRepository states;
    private final ExpenseContributionRepository contributions;
    private final MemberBalanceRepository balances;
    private final LedgerEntryRepository entries;
    private final NotificationService notifications;
    public ExpenseEventHandler(ExpenseBalanceStateRepository states, ExpenseContributionRepository contributions, MemberBalanceRepository balances, LedgerEntryRepository entries, NotificationService notifications) {
        this.states=states; this.contributions=contributions; this.balances=balances; this.entries=entries; this.notifications=notifications;
    }
    @Transactional
    public void expenseRecorded(String groupId,String expenseId,long version,Map<String,BigDecimal> netAmounts) { apply(groupId,expenseId,version,netAmounts,false,"RECORDED"); }
    @Transactional
    public void expenseCorrected(String groupId,String expenseId,long version,Map<String,BigDecimal> netAmounts) { apply(groupId,expenseId,version,netAmounts,true,"CORRECTED"); }
    @Transactional
    public void expenseDeleted(String groupId,String expenseId,long version) {
        validateIds(groupId,expenseId); ExpenseBalanceStateEntity state=states.findByIdForUpdate(ExpenseBalanceStateEntity.key(groupId,expenseId)).orElseThrow(()->new IllegalArgumentException("Expense does not exist"));
        if(version<=state.getLastVersion()) return;
        if(state.isActive()) reverseExisting(groupId,expenseId,"DELETED");
        state.update(version,false);
    }
    private void apply(String groupId,String expenseId,long version,Map<String,BigDecimal> amounts,boolean correction,String type) {
        validateIds(groupId,expenseId); validateAmounts(amounts);
        String key=ExpenseBalanceStateEntity.key(groupId,expenseId);
        ExpenseBalanceStateEntity state=states.findByIdForUpdate(key).orElse(null);
        if(state!=null && version<=state.getLastVersion()) return; // duplicate or stale event
        if(state==null && correction) throw new IllegalArgumentException("Cannot correct an unknown expense");
        if(state!=null && !state.isActive() && !correction) throw new IllegalArgumentException("Deleted expense cannot be recorded again");
        if(state!=null && state.isActive()) reverseExisting(groupId,expenseId,"REVERSED");
        addToBalances(groupId,amounts); append(groupId,expenseId,amounts,type);
        // Every member whose balance changes is told about it (the amount is their share of the change, + or -).
        amounts.forEach((member,delta)->{ if(delta.signum()!=0) notifications.send(groupId,member,correction?NotificationType.EXPENSE_UPDATED:NotificationType.EXPENSE_ADDED,null,delta); });
        contributions.deleteByGroupIdAndExpenseId(groupId,expenseId);
        amounts.forEach((member,amount)->contributions.save(new ExpenseContributionEntity(groupId,expenseId,member,amount)));
        if(state==null) states.save(new ExpenseBalanceStateEntity(groupId,expenseId,version,true)); else state.update(version,true);
    }
    private void reverseExisting(String groupId,String expenseId,String type) {
        List<ExpenseContributionEntity> old=contributions.findByGroupIdAndExpenseId(groupId,expenseId);
        Map<String,BigDecimal> reverse=new LinkedHashMap<>();
        old.forEach(c->reverse.put(c.getMemberId(),c.getNetAmount().negate()));
        if(!reverse.isEmpty()){addToBalances(groupId,reverse);append(groupId,expenseId,reverse,type);}
        contributions.deleteByGroupIdAndExpenseId(groupId,expenseId);
    }
    private void addToBalances(String groupId,Map<String,BigDecimal> changes) {
        Map<String,MemberBalanceEntity> current=new HashMap<>(); balances.findByGroupIdForUpdate(groupId).forEach(b->current.put(b.getMemberId(),b));
        changes.forEach((member,delta)->{ MemberBalanceEntity old=current.get(member); BigDecimal next=(old==null?BigDecimal.ZERO:old.getAmount()).add(delta); if(old!=null) { old.updateAmount(next); balances.save(old); } else { balances.save(new MemberBalanceEntity(groupId,member,next)); } });
    }
    private void append(String groupId,String expenseId,Map<String,BigDecimal> amounts,String type) {
        int index=(int)entries.findByGroupIdOrderByEntryIndexAscIdAsc(groupId).stream().mapToInt(LedgerEntryEntity::getEntryIndex).max().orElse(-1)+1;
        amounts.forEach((member,amount)->entries.save(new LedgerEntryEntity(groupId,index,expenseId,member,amount,type)));
    }
    private void validateIds(String groupId,String expenseId){if(groupId==null||groupId.isBlank()||expenseId==null||expenseId.isBlank()) throw new IllegalArgumentException("Group and expense IDs are required");}
    private void validateAmounts(Map<String,BigDecimal> amounts){if(amounts==null||amounts.isEmpty()) throw new IllegalArgumentException("Expense amounts are required"); BigDecimal total=BigDecimal.ZERO; for(var e:amounts.entrySet()){if(e.getKey()==null||e.getKey().isBlank()||e.getValue()==null) throw new IllegalArgumentException("Invalid member amount"); total=total.add(e.getValue());} if(total.compareTo(BigDecimal.ZERO)!=0) throw new IllegalArgumentException("Expense amounts must sum to zero");}
}
