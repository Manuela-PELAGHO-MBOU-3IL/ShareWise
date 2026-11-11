package com.sharewise.expenses.infrastructure.groups;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Local copy of a group member in the expenses module.
 * A member who leaves is kept (old expenses still mention them) but marked inactive.
 */
@Entity
@Table(name = "expense_members")
public class ExpenseMemberEntity {

    @Id
    @Column(length = 80)
    private String id;

    @Column(name = "group_id", nullable = false, length = 36)
    private String groupId;

    @Column(name = "member_id", nullable = false, length = 36)
    private String memberId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(nullable = false)
    private boolean active;

    protected ExpenseMemberEntity() {
        // for JPA
    }

    public ExpenseMemberEntity(String groupId, String memberId, String displayName) {
        this.id = key(groupId, memberId);
        this.groupId = groupId;
        this.memberId = memberId;
        this.displayName = displayName;
        this.active = true;
    }

    public static String key(String groupId, String memberId) {
        return groupId + ":" + memberId;
    }

    public void rejoin(String displayName) {
        this.displayName = displayName;
        this.active = true;
    }

    public void leave() {
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }
}
