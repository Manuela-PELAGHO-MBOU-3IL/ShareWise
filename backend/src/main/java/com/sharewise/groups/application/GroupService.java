package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Invitation;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.NotAllowedException;
import com.sharewise.groups.domain.Role;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.groups.domain.event.MemberLeft;
import com.sharewise.groups.domain.event.MemberRenamed;
import com.sharewise.groups.infrastructure.persistence.GroupEntity;
import com.sharewise.groups.infrastructure.persistence.GroupRepository;
import com.sharewise.shared.AccountId;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Application service of the groups module.
 * Each use case follows the same steps: load, check permissions, call the domain, save, publish events.
 */
@Service
public class GroupService {

    private final GroupRepository groups;
    private final ApplicationEventPublisher events;
    private final ObjectProvider<MemberBalanceChecker> balanceChecker;
    private final CurrencyCatalog currencies;

    public GroupService(GroupRepository groups, ApplicationEventPublisher events,
                        ObjectProvider<MemberBalanceChecker> balanceChecker, CurrencyCatalog currencies) {
        this.groups = groups;
        this.events = events;
        this.balanceChecker = balanceChecker;
        this.currencies = currencies;
    }

    // ----- Creating and reading groups -----

    @Transactional
    public Group createGroup(String name, String currencyCode, String creatorName) {
        return createGroup(name, currencyCode, creatorName, null);
    }

    // The creator's membership is linked to their account (null: a guest, used in tests).
    // The group currency is mandatory: it is the currency of the balances and settlements of the group.
    // It must be a currency the currency module can convert.
    @Transactional
    public Group createGroup(String name, String currencyCode, String creatorName, AccountId creatorAccount) {
        Group group = Group.create(name, currencyCode, creatorName, creatorAccount);
        currencies.requireSupported(group.getCurrency());
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new GroupCreated(group.getId(), group.getName(), group.getCurrency().getCurrencyCode()));
        Membership creator = group.getMemberships().get(0);
        events.publishEvent(new MemberJoined(group.getId(), creator.getMemberId(), creator.getDisplayName()));
        return group;
    }

    @Transactional(readOnly = true)
    public Group getGroup(GroupId groupId) {
        return groups.findById(groupId.value())
                .map(GroupEntity::toDomain)
                .orElseThrow(() -> new GroupNotFoundException(groupId));
    }

    @Transactional(readOnly = true)
    public List<Group> listGroups() {
        return groups.findAll().stream().map(GroupEntity::toDomain).toList();
    }

    @Transactional(readOnly = true)
    public List<Group> listGroupsOf(AccountId accountId) {
        return groups.findByMemberAccount(accountId.value()).stream().map(GroupEntity::toDomain).toList();
    }

    // Which member of the group is this account? Refused if the account is not in the group.
    @Transactional(readOnly = true)
    public MemberId memberIdOf(GroupId groupId, AccountId accountId) {
        return getGroup(groupId).memberIdOf(accountId)
                .orElseThrow(() -> new NotAllowedException("You are not a member of this group"));
    }

    // Public query for other modules (e.g. expenses).
    @Transactional(readOnly = true)
    public boolean isMember(GroupId groupId, MemberId memberId) {
        return groups.findById(groupId.value())
                .map(entity -> entity.toDomain().isMember(memberId))
                .orElse(false);
    }

    // ----- Use cases started by a member (the actor): permissions are checked first -----

    @Transactional
    public Membership addMember(GroupId groupId, MemberId actor, String displayName) {
        Group group = getGroup(groupId);
        group.checkCanAddMembers(actor);
        return addMember(group, displayName);
    }

    @Transactional
    public Membership renameMember(GroupId groupId, MemberId actor, MemberId memberId, String newName) {
        Group group = getGroup(groupId);
        group.checkCanRename(actor, memberId);
        Membership membership = group.renameMember(memberId, newName);
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new MemberRenamed(group.getId(), memberId, membership.getDisplayName()));
        return membership;
    }

    @Transactional
    public Membership changeRole(GroupId groupId, MemberId actor, MemberId memberId, Role newRole) {
        Group group = getGroup(groupId);
        group.checkCanChangeRoles(actor);
        return changeRole(group, memberId, newRole);
    }

    @Transactional
    public void removeMember(GroupId groupId, MemberId actor, MemberId memberId) {
        Group group = getGroup(groupId);
        group.checkCanRemove(actor, memberId);
        removeMember(group, memberId);
    }

    // ----- Invitations -----

    @Transactional
    public Invitation invite(GroupId groupId, MemberId actor, MemberId guestMemberId) {
        Group group = getGroup(groupId);
        Invitation invitation = group.invite(actor, guestMemberId, Instant.now());
        groups.save(GroupEntity.fromDomain(group));
        return invitation;
    }

    @Transactional
    public void revokeInvitation(GroupId groupId, MemberId actor, String code) {
        Group group = getGroup(groupId);
        group.revokeInvitation(actor, code);
        groups.save(GroupEntity.fromDomain(group));
    }

    @Transactional(readOnly = true)
    public Group findGroupByInvitation(String code) {
        return groups.findByInvitationCode(code)
                .map(GroupEntity::toDomain)
                .orElseThrow(InvitationNotFoundException::new);
    }

    // A new member is announced to the other modules; a guest taking over their place is not new.
    @Transactional
    public Group acceptInvitation(String code, AccountId account, String accountName) {
        Group group = findGroupByInvitation(code);
        boolean forNewMember = group.findInvitation(code).getGuestMemberId() == null;
        Membership membership = group.acceptInvitation(code, account, accountName, Instant.now());
        groups.save(GroupEntity.fromDomain(group));

        if (forNewMember) {
            events.publishEvent(new MemberJoined(group.getId(), membership.getMemberId(), membership.getDisplayName()));
        }
        return group;
    }

    // ----- Same use cases without an actor, for other modules and tests -----

    @Transactional
    public Membership addMember(GroupId groupId, String displayName) {
        return addMember(getGroup(groupId), displayName);
    }

    @Transactional
    public Membership changeRole(GroupId groupId, MemberId memberId, Role newRole) {
        return changeRole(getGroup(groupId), memberId, newRole);
    }

    @Transactional
    public void removeMember(GroupId groupId, MemberId memberId) {
        removeMember(getGroup(groupId), memberId);
    }

    // ----- Shared steps: call the domain, save, publish events -----

    private Membership addMember(Group group, String displayName) {
        Membership membership = group.addMember(displayName);
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new MemberJoined(group.getId(), membership.getMemberId(), membership.getDisplayName()));
        return membership;
    }

    private Membership changeRole(Group group, MemberId memberId, Role newRole) {
        Membership membership = group.changeRole(memberId, newRole);
        groups.save(GroupEntity.fromDomain(group));
        return membership;
    }

    // A member can only leave once all their debts in the group are settled.
    private void removeMember(Group group, MemberId memberId) {
        if (!group.isMember(memberId)) {
            throw new IllegalArgumentException("Member not found in this group");
        }
        MemberBalanceChecker checker = balanceChecker.getIfAvailable();
        if (checker != null && checker.hasOpenBalance(group.getId(), memberId)) {
            throw new IllegalStateException("This member still has an open balance. Settle up before leaving the group.");
        }
        Membership removed = group.removeMember(memberId);
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new MemberLeft(group.getId(), removed.getMemberId()));
    }
}
