package com.sharewise.balances.infrastructure.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "expense_balance_states")
public class ExpenseBalanceStateEntity {
    @Id private String id;
    @Column(name="group_id", nullable=false) private String groupId;
    @Column(name="expense_id", nullable=false) private String expenseId;
    @Column(name="last_version", nullable=false) private long lastVersion;
    @Column(nullable=false) private boolean active;
    @Version private long entityVersion;
    protected ExpenseBalanceStateEntity() {}
    public ExpenseBalanceStateEntity(String groupId, String expenseId, long version, boolean active) {
        this.id = key(groupId, expenseId); this.groupId=groupId; this.expenseId=expenseId; this.lastVersion=version; this.active=active;
    }
    public static String key(String groupId, String expenseId) { return groupId + "::" + expenseId; }
    public long getLastVersion(){return lastVersion;} public boolean isActive(){return active;}
    public void update(long version, boolean active){this.lastVersion=version; this.active=active;}
}
