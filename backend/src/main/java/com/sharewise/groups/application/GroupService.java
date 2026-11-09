package com.sharewise.groups.application;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.event.GroupCreated;
import com.sharewise.groups.domain.event.MemberJoined;
import com.sharewise.groups.infrastructure.persistence.GroupEntity;
import com.sharewise.groups.infrastructure.persistence.GroupRepository;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Application service of the groups module.
 * Each use case follows the same steps: load, call the domain, save, publish events.
 */
@Service
public class GroupService {

    private final GroupRepository groups;
    private final ApplicationEventPublisher events;

    public GroupService(GroupRepository groups, ApplicationEventPublisher events) {
        this.groups = groups;
        this.events = events;
    }

    @Transactional
    public Group createGroup(String name, String currencyCode, String creatorName) {
        Group group = Group.create(name, currencyCode, creatorName);
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new GroupCreated(group.getId(), group.getName(), group.getCurrency().getCurrencyCode()));
        Membership creator = group.getMemberships().get(0);
        events.publishEvent(new MemberJoined(group.getId(), creator.getMemberId(), creator.getDisplayName()));
        return group;
    }

    @Transactional
    public Membership addMember(GroupId groupId, String displayName) {
        Group group = getGroup(groupId);
        Membership membership = group.addMember(displayName);
        groups.save(GroupEntity.fromDomain(group));

        events.publishEvent(new MemberJoined(group.getId(), membership.getMemberId(), membership.getDisplayName()));
        return membership;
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

    // Public query for other modules (e.g. expenses).
    @Transactional(readOnly = true)
    public boolean isMember(GroupId groupId, MemberId memberId) {
        return groups.findById(groupId.value())
                .map(entity -> entity.toDomain().isMember(memberId))
                .orElse(false);
    }
}
