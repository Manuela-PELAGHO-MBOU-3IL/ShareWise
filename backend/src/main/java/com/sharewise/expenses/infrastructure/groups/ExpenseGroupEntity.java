package com.sharewise.expenses.infrastructure.groups;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Local copy of a group in the expenses module: only what expenses needs (its currency). */
@Entity
@Table(name = "expense_groups")
public class ExpenseGroupEntity {

    @Id
    @Column(name = "group_id", length = 36)
    private String groupId;

    @Column(nullable = false, length = 3)
    private String currency;

    protected ExpenseGroupEntity() {
        // for JPA
    }

    public ExpenseGroupEntity(String groupId, String currency) {
        this.groupId = groupId;
        this.currency = currency;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getCurrency() {
        return currency;
    }
}
