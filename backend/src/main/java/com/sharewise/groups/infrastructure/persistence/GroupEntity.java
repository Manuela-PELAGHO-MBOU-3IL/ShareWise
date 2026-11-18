package com.sharewise.groups.infrastructure.persistence;

import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Invitation;
import com.sharewise.groups.domain.Membership;
import com.sharewise.shared.AccountId;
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
 * Persistence model of a group (tables groups_group, groups_membership, groups_invitation).
 * Storage only: business rules live in domain/Group.
 * Invitations are loaded lazily, inside the transactions of GroupService.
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

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "groups_invitation", joinColumns = @JoinColumn(name = "group_id"))
    private List<InvitationEmbeddable> invitations = new ArrayList<>();

    protected GroupEntity() {
    }

    // Mapping between the domain model and the persistence model.
    public static GroupEntity fromDomain(Group group) {
        GroupEntity entity = new GroupEntity();
        entity.id = group.getId().value();
        entity.name = group.getName();
        entity.currency = group.getCurrency().getCurrencyCode();
        for (Membership m : group.getMemberships()) {
            String accountId = m.hasAccount() ? m.getAccountId().value() : null;
            entity.memberships.add(new MembershipEmbeddable(m.getMemberId().value(), m.getDisplayName(), m.getRole(),
                    accountId));
        }
        for (Invitation i : group.getInvitations()) {
            String guest = i.getGuestMemberId() == null ? null : i.getGuestMemberId().value();
            entity.invitations.add(new InvitationEmbeddable(i.getCode(), guest, i.getInvitedBy().value(),
                    i.getCreatedAt(), i.getExpiresAt(), i.getStatus()));
        }
        return entity;
    }

    public Group toDomain() {
        List<Membership> domainMemberships = new ArrayList<>();
        for (MembershipEmbeddable m : memberships) {
            AccountId accountId = m.getAccountId() == null ? null : AccountId.of(m.getAccountId());
            domainMemberships.add(new Membership(MemberId.of(m.getMemberId()), m.getDisplayName(), m.getRole(),
                    accountId));
        }
        List<Invitation> domainInvitations = new ArrayList<>();
        for (InvitationEmbeddable i : invitations) {
            MemberId guest = i.getGuestMemberId() == null ? null : MemberId.of(i.getGuestMemberId());
            domainInvitations.add(new Invitation(i.getCode(), guest, MemberId.of(i.getInvitedBy()), i.getCreatedAt(),
                    i.getExpiresAt(), i.getStatus()));
        }
        return Group.restore(GroupId.of(id), name, Currency.getInstance(currency), domainMemberships,
                domainInvitations);
    }
}
