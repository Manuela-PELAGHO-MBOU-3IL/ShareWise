package com.sharewise.balances.infrastructure.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "group_ledgers")
public class GroupLedgerEntity {

    @Id
    @Column(name = "group_id", nullable = false)
    private String groupId;

    protected GroupLedgerEntity() {
    }

    public GroupLedgerEntity(String groupId) {
        this.groupId = groupId;
    }

    public String getGroupId() {
        return groupId;
    }
}