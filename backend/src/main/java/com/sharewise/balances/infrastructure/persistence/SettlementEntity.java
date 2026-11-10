package com.sharewise.balances.infrastructure.persistence;

import com.sharewise.balances.domain.Settlement;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="settlements")
public class SettlementEntity {
    @Id private String id;
    @Column(name="group_id", nullable=false) private String groupId;
    @Column(name="debtor_id", nullable=false) private String debtorId;
    @Column(name="creditor_id", nullable=false) private String creditorId;
    @Column(nullable=false, precision=19, scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Settlement.Status status;
    protected SettlementEntity() {}
    public SettlementEntity(Settlement s) { id=s.getId(); groupId=s.getGroupId(); debtorId=s.getDebtorId(); creditorId=s.getCreditorId(); amount=s.getAmount(); status=s.getStatus(); }
    public Settlement toDomain() { return new Settlement(id,groupId,debtorId,creditorId,amount,status); }
    public String getId(){return id;} public String getGroupId(){return groupId;} public String getDebtorId(){return debtorId;} public String getCreditorId(){return creditorId;} public BigDecimal getAmount(){return amount;} public Settlement.Status getStatus(){return status;}
    public void updateStatus(Settlement.Status value){status=value;}
}
