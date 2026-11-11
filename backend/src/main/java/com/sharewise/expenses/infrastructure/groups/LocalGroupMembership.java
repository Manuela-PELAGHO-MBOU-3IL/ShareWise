package com.sharewise.expenses.infrastructure.groups;

import com.sharewise.expenses.application.port.out.GroupMembershipQuery;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.groups.domain.event.MemberLeft;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.Optional;

/**
 * Adapter for the GroupMembershipQuery port.
 * Listens to the events of the groups module and keeps a local copy of the groups and their members,
 * so the expenses module never reads the inside of the groups module.
 * The listeners are synchronous: they run in the transaction that publishes the event.
 */
@Component
public class LocalGroupMembership implements GroupMembershipQuery {

    private final ExpenseGroupRepository groups;
    private final ExpenseMemberRepository members;

    public LocalGroupMembership(ExpenseGroupRepository groups, ExpenseMemberRepository members) {
        this.groups = groups;
        this.members = members;
    }

    @EventListener
    @Transactional
    public void on(GroupCreated event) {
        groups.save(new ExpenseGroupEntity(event.groupId().value(), event.currency()));
    }

    @EventListener
    @Transactional
    public void on(MemberJoined event) {
        String key = ExpenseMemberEntity.key(event.groupId().value(), event.memberId().value());
        members.findById(key).ifPresentOrElse(
                member -> member.rejoin(event.displayName()),
                () -> members.save(new ExpenseMemberEntity(event.groupId().value(), event.memberId().value(),
                        event.displayName())));
    }

    @EventListener
    @Transactional
    public void on(MemberLeft event) {
        members.findById(ExpenseMemberEntity.key(event.groupId().value(), event.memberId().value()))
                .ifPresent(ExpenseMemberEntity::leave);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Currency> groupCurrency(GroupId groupId) {
        return groups.findById(groupId.value()).map(group -> Currency.getInstance(group.getCurrency()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isMember(GroupId groupId, MemberId memberId) {
        return members.findById(ExpenseMemberEntity.key(groupId.value(), memberId.value()))
                .map(ExpenseMemberEntity::isActive)
                .orElse(false);
    }
}
