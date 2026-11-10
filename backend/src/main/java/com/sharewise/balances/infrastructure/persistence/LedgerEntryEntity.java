
package com.sharewise.balances.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "ledger_entries",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"group_id", "entry_index", "member_id"}
    )
)
public class LedgerEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private String groupId;

    @Column(name = "entry_index", nullable = false)
    private int entryIndex;

    @Column(name = "expense_id", nullable = false)
    private String expenseId;

    @Column(name = "member_id", nullable = false)
    private String memberId;

    @Column(name = "net_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal netAmount;

    @Column(nullable = false)
    private String type;

    protected LedgerEntryEntity() {
    }

    public LedgerEntryEntity(
            String groupId,
            int entryIndex,
            String expenseId,
            String memberId,
            BigDecimal netAmount,
            String type) {
        this.groupId = groupId;
        this.entryIndex = entryIndex;
        this.expenseId = expenseId;
        this.memberId = memberId;
        this.netAmount = netAmount;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    public int getEntryIndex() {
        return entryIndex;
    }

    public String getExpenseId() {
        return expenseId;
    }

    public String getMemberId() {
        return memberId;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public String getType() {
        return type;
    }
}
