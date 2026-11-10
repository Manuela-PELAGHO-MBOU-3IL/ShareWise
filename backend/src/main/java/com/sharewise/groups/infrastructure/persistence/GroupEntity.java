package com.sharewise.groups.infrastructure.persistence;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Currency;
import java.util.List;

/**
 * Persistence model of a group (table groups_group).
 * Storage only: business rules live in domain/Group.
 */
@Entity
@Table(name = "groups_group")
public class GroupEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 3)
    private String currency;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "groups_membership", joinColumns = @JoinColumn(name = "group_id"))
    private List<MembershipEmbeddable> memberships = new ArrayList<>();

    protected GroupEntity() {
    }

    // Mapping between the domain model and the persistence model.
    public static GroupEntity fromDomain(Group group) {
        GroupEntity entity = new GroupEntity();
        entity.id = group.getId().value();
        entity.name = group.getName();
        entity.currency = group.getCurrency().getCurrencyCode();
        for (Membership m : group.getMemberships()) {
            entity.memberships.add(new MembershipEmbeddable(m.getMemberId().value(), m.getDisplayName(), m.getRole()));
        }
        return entity;
    }

    public Group toDomain() {
        List<Membership> domainMemberships = new ArrayList<>();
        for (MembershipEmbeddable m : memberships) {
            domainMemberships.add(new Membership(MemberId.of(m.getMemberId()), m.getDisplayName(), m.getRole()));
        }
        return Group.restore(GroupId.of(id), name, Currency.getInstance(currency), domainMemberships);
    }
}
