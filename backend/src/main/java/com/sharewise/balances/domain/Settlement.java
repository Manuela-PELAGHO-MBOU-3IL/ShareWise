package com.sharewise.balances.domain;

import java.math.BigDecimal;
import java.util.UUID;

public final class Settlement {
    public enum Status { PENDING, CONFIRMED, REJECTED }

    /**
     * How the debt is repaid.
     * CASH: handed over outside the app, the creditor confirms the reception in the app (PENDING until then).
     * CARD: paid in the app by bank card, the settlement is CONFIRMED immediately.
     */
    public enum Method { CASH, CARD }

    private final String id;
    private final String groupId;
    private final String debtorId;
    private final String creditorId;
    private final BigDecimal amount;
    private final Method method;
    private Status status;

    /** A new cash repayment declared by the debtor, waiting for the creditor's confirmation. */
    public Settlement(String groupId, String debtorId, String creditorId, BigDecimal amount) {
        this(UUID.randomUUID().toString(), groupId, debtorId, creditorId, amount, Status.PENDING, Method.CASH);
    }

    /** Settlement already stored before payment methods existed: it was a cash repayment. */
    public Settlement(String id, String groupId, String debtorId, String creditorId, BigDecimal amount, Status status) {
        this(id, groupId, debtorId, creditorId, amount, status, Method.CASH);
    }

    public Settlement(String id, String groupId, String debtorId, String creditorId, BigDecimal amount, Status status, Method method) {
        if (blank(id) || blank(groupId) || blank(debtorId) || blank(creditorId)) throw new IllegalArgumentException("IDs must not be blank");
        if (debtorId.equals(creditorId)) throw new IllegalArgumentException("Debtor and creditor must be different");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Settlement amount must be positive");
        if (status == null || method == null) throw new IllegalArgumentException("Status and method are required");
        this.id=id; this.groupId=groupId; this.debtorId=debtorId; this.creditorId=creditorId; this.amount=amount; this.status=status; this.method=method;
    }

    /** A repayment paid by bank card in the app: nobody has to confirm it, so it is CONFIRMED from the start. */
    public static Settlement paidByCard(String groupId, String debtorId, String creditorId, BigDecimal amount) {
        return new Settlement(UUID.randomUUID().toString(), groupId, debtorId, creditorId, amount, Status.CONFIRMED, Method.CARD);
    }

    /** Cash received: the creditor ticked "I received the cash" directly, so it is CONFIRMED from the start. */
    public static Settlement cashReceived(String groupId, String debtorId, String creditorId, BigDecimal amount) {
        return new Settlement(UUID.randomUUID().toString(), groupId, debtorId, creditorId, amount, Status.CONFIRMED, Method.CASH);
    }

    public void confirm(String actorId) { requireCreditor(actorId); requirePending(); status=Status.CONFIRMED; }
    public void reject(String actorId) { requireCreditor(actorId); requirePending(); status=Status.REJECTED; }
    private void requireCreditor(String actor) { if (!creditorId.equals(actor)) throw new IllegalArgumentException("Only the creditor can decide this settlement"); }
    private void requirePending() { if (status != Status.PENDING) throw new IllegalStateException("Settlement is no longer pending"); }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    public String getId(){return id;} public String getGroupId(){return groupId;} public String getDebtorId(){return debtorId;} public String getCreditorId(){return creditorId;} public BigDecimal getAmount(){return amount;} public Status getStatus(){return status;} public Method getMethod(){return method;}
}
