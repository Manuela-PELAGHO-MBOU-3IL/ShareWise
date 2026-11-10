package com.sharewise.balances.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "member_balances",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"group_id", "member_id"}
    )
)
public class MemberBalanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private String groupId;

    @Column(name = "member_id", nullable = false)
    private String memberId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    protected MemberBalanceEntity() {
    }

    public MemberBalanceEntity(
            String groupId,
            String memberId,
            BigDecimal amount) {
        this.groupId = groupId;
        this.memberId = memberId;
        this.amount = amount;
    }

    public Long getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getMemberId() {
        return memberId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void updateAmount(BigDecimal amount) {
        this.amount = amount;
    }
}