package com.sharewise.balances.domain;

import java.math.BigDecimal;
import java.util.UUID;

public final class Settlement {
    public enum Status { PENDING, CONFIRMED, REJECTED }
    private final String id;
    private final String groupId;
    private final String debtorId;
    private final String creditorId;
    private final BigDecimal amount;
    private Status status;

    public Settlement(String groupId, String debtorId, String creditorId, BigDecimal amount) {
        this(UUID.randomUUID().toString(), groupId, debtorId, creditorId, amount, Status.PENDING);
    }
    public Settlement(String id, String groupId, String debtorId, String creditorId, BigDecimal amount, Status status) {
        if (blank(id) || blank(groupId) || blank(debtorId) || blank(creditorId)) throw new IllegalArgumentException("IDs must not be blank");
        if (debtorId.equals(creditorId)) throw new IllegalArgumentException("Debtor and creditor must be different");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Settlement amount must be positive");
        this.id=id; this.groupId=groupId; this.debtorId=debtorId; this.creditorId=creditorId; this.amount=amount; this.status=status;
    }
    public void confirm(String actorId) { requireCreditor(actorId); requirePending(); status=Status.CONFIRMED; }
    public void reject(String actorId) { requireCreditor(actorId); requirePending(); status=Status.REJECTED; }
    private void requireCreditor(String actor) { if (!creditorId.equals(actor)) throw new IllegalArgumentException("Only the creditor can decide this settlement"); }
    private void requirePending() { if (status != Status.PENDING) throw new IllegalStateException("Settlement is no longer pending"); }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    public String getId(){return id;} public String getGroupId(){return groupId;} public String getDebtorId(){return debtorId;} public String getCreditorId(){return creditorId;} public BigDecimal getAmount(){return amount;} public Status getStatus(){return status;}
}
