package com.sharewise.balances.infrastructure.persistence;

import com.sharewise.balances.domain.Settlement;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="settlements")
public class SettlementEntity {
    @Id private String id;
    @Column(name="group_id", nullable=false) private String groupId;
    @Column(name="debtor_id", nullable=false) private String debtorId;
    @Column(name="creditor_id", nullable=false) private String creditorId;
    @Column(nullable=false, precision=19, scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Settlement.Status status;
    // Nullable on purpose: rows created before payment methods existed have no value (they were cash repayments),
    // and a NOT NULL column could not be added to the existing table by hibernate ddl-auto=update.
    @Enumerated(EnumType.STRING) @Column(name="method", length=16) private Settlement.Method method;
    // Nullable: rows created before the history existed have no date.
    @Column(name="created_at") private Instant createdAt;
    protected SettlementEntity() {}
    public SettlementEntity(Settlement s) { id=s.getId(); groupId=s.getGroupId(); debtorId=s.getDebtorId(); creditorId=s.getCreditorId(); amount=s.getAmount(); status=s.getStatus(); method=s.getMethod(); createdAt=Instant.now(); }
    public Settlement toDomain() { return new Settlement(id,groupId,debtorId,creditorId,amount,status,method==null ? Settlement.Method.CASH : method); }
    public String getId(){return id;} public String getGroupId(){return groupId;} public String getDebtorId(){return debtorId;} public String getCreditorId(){return creditorId;} public BigDecimal getAmount(){return amount;} public Settlement.Status getStatus(){return status;}
    public Settlement.Method getMethod(){return method==null ? Settlement.Method.CASH : method;}
    public Instant getCreatedAt(){return createdAt;}
    public void updateStatus(Settlement.Status value){status=value;}
}
