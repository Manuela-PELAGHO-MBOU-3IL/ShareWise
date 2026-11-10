package com.sharewise.balances.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="expense_balance_contributions", uniqueConstraints=@UniqueConstraint(columnNames={"group_id","expense_id","member_id"}))
public class ExpenseContributionEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="group_id",nullable=false) private String groupId;
    @Column(name="expense_id",nullable=false) private String expenseId;
    @Column(name="member_id",nullable=false) private String memberId;
    @Column(name="net_amount",nullable=false,precision=19,scale=2) private BigDecimal netAmount;
    protected ExpenseContributionEntity() {}
    public ExpenseContributionEntity(String groupId,String expenseId,String memberId,BigDecimal amount){this.groupId=groupId;this.expenseId=expenseId;this.memberId=memberId;this.netAmount=amount;}
    public String getMemberId(){return memberId;} public BigDecimal getNetAmount(){return netAmount;}
}
