package com.sharewise.expenses.domain;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Aggregate root: an amount spent for a group, paid by one or more members
 * and shared between some members.
 *
 * Invariants:
 *  - a description of 1 to 100 characters and a positive total;
 *  - the payments add up to the total, each payer appears once;
 *  - the shares add up to the total (to the cent);
 *  - every change increases the version, so Balances can ignore old or duplicate events;
 *  - a deleted expense can no longer be changed;
 *  - the total is always in the currency of the group; if the user entered it in another currency,
 *    that original amount is kept next to it (see OriginalAmount) but never used for the balances.
 *
 * The rule "every payer and participant is a member of the group" needs the group,
 * so it is checked by the application service.
 */
public final class Expense {

    public static final int MAX_DESCRIPTION_LENGTH = 100;

    private final ExpenseId id;
    private final GroupId groupId;
    private String description;
    private Money total;
    private LocalDate date;
    private List<Payment> payments;
    private SplitMethod splitMethod;
    private List<Share> shares;
    private OriginalAmount original; // null when entered in the currency of the group
    private long version;
    private boolean deleted;

    private Expense(ExpenseId id, GroupId groupId, long version, boolean deleted) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.groupId = Objects.requireNonNull(groupId, "groupId must not be null");
        this.version = version;
        this.deleted = deleted;
    }

    /** Records a new expense (version 1). */
    public static Expense record(GroupId groupId, String description, Money total, LocalDate date,
                                 List<Payment> payments, SplitMethod splitMethod) {
        return record(groupId, description, total, date, payments, splitMethod, null);
    }

    /** Same, for an amount that was entered in another currency (original may be null). */
    public static Expense record(GroupId groupId, String description, Money total, LocalDate date,
                                 List<Payment> payments, SplitMethod splitMethod, OriginalAmount original) {
        Expense expense = new Expense(ExpenseId.newId(), groupId, 1, false);
        expense.apply(description, total, date, payments, splitMethod, original);
        return expense;
    }

    /** Rebuilds an existing expense, e.g. when loaded from the database. */
    public static Expense restore(ExpenseId id, GroupId groupId, String description, Money total, LocalDate date,
                                  List<Payment> payments, SplitMethod splitMethod, long version, boolean deleted) {
        return restore(id, groupId, description, total, date, payments, splitMethod, null, version, deleted);
    }

    public static Expense restore(ExpenseId id, GroupId groupId, String description, Money total, LocalDate date,
                                  List<Payment> payments, SplitMethod splitMethod, OriginalAmount original,
                                  long version, boolean deleted) {
        Expense expense = new Expense(id, groupId, version, deleted);
        expense.apply(description, total, date, payments, splitMethod, original);
        return expense;
    }

    /** Replaces the content of the expense and moves to the next version. */
    public void correct(String description, Money total, LocalDate date,
                        List<Payment> payments, SplitMethod splitMethod) {
        correct(description, total, date, payments, splitMethod, null);
    }

    /** Same, for an amount that was entered in another currency (original may be null). */
    public void correct(String description, Money total, LocalDate date,
                        List<Payment> payments, SplitMethod splitMethod, OriginalAmount original) {
        requireNotDeleted();
        apply(description, total, date, payments, splitMethod, original);
        version++;
    }

    public void delete() {
        requireNotDeleted();
        deleted = true;
        version++;
    }

    /**
     * What each involved member gains or loses with this expense: what they paid minus their share.
     * Positive = the member is owed money, negative = the member owes money. The sum is always 0.
     * Example: Alice pays 90 for Alice, Ben and Chloe gives { Alice: +60, Ben: -30, Chloe: -30 }.
     */
    public Map<MemberId, Money> netAmounts() {
        Map<MemberId, Money> net = new LinkedHashMap<>();
        for (Payment payment : payments) {
            net.merge(payment.payer(), payment.amount(), Money::add);
        }
        for (Share share : shares) {
            net.merge(share.member(), share.amount().negate(), Money::add);
        }
        return Collections.unmodifiableMap(net);
    }

    /** Every member who paid or takes part in the expense. */
    public Set<MemberId> involvedMembers() {
        Set<MemberId> members = new LinkedHashSet<>();
        payments.forEach(p -> members.add(p.payer()));
        members.addAll(splitMethod.participants());
        return members;
    }

    private void apply(String description, Money total, LocalDate date,
                       List<Payment> payments, SplitMethod splitMethod, OriginalAmount original) {
        String cleanedDescription = cleanDescription(description);
        Objects.requireNonNull(total, "total must not be null");
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(splitMethod, "split method must not be null");
        if (!total.isPositive()) {
            throw new IllegalArgumentException("The amount of an expense must be positive");
        }
        if (original != null && original.amount().currency().equals(total.currency())) {
            throw new IllegalArgumentException("The original amount must be in another currency than " + total.currency());
        }
        List<Payment> checkedPayments = checkPayments(payments, total);
        List<Share> computedShares = splitMethod.computeShares(total);
        Money shareSum = computedShares.stream().map(Share::amount).reduce(Money.zero(total.currency()), Money::add);
        if (!shareSum.equals(total)) {
            // Cannot happen with the split methods above; kept as a safety net for the main invariant.
            throw new IllegalStateException("The shares add up to " + shareSum + " instead of " + total);
        }

        this.description = cleanedDescription;
        this.total = total;
        this.date = date;
        this.payments = checkedPayments;
        this.splitMethod = splitMethod;
        this.shares = List.copyOf(computedShares);
        this.original = original;
    }

    private static List<Payment> checkPayments(List<Payment> payments, Money total) {
        if (payments == null || payments.isEmpty()) {
            throw new IllegalArgumentException("An expense needs at least one payer");
        }
        Set<MemberId> payers = new HashSet<>();
        Money sum = Money.zero(total.currency());
        for (Payment payment : payments) {
            Objects.requireNonNull(payment, "payment must not be null");
            if (!payers.add(payment.payer())) {
                throw new IllegalArgumentException("A payer appears twice");
            }
            sum = sum.add(payment.amount());
        }
        if (!sum.equals(total)) {
            throw new IllegalArgumentException("The payments add up to " + sum + " but the expense is " + total);
        }
        return List.copyOf(payments);
    }

    private void requireNotDeleted() {
        if (deleted) {
            throw new IllegalStateException("This expense has been deleted");
        }
    }

    private static String cleanDescription(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Description must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Description must be at most " + MAX_DESCRIPTION_LENGTH + " characters");
        }
        return trimmed;
    }

    public ExpenseId getId() {
        return id;
    }

    public GroupId getGroupId() {
        return groupId;
    }

    public String getDescription() {
        return description;
    }

    public Money getTotal() {
        return total;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public SplitMethod getSplitMethod() {
        return splitMethod;
    }

    public List<Share> getShares() {
        return shares;
    }

    /** The amount as entered, when it was entered in another currency than the group's. */
    public Optional<OriginalAmount> getOriginal() {
        return Optional.ofNullable(original);
    }

    public long getVersion() {
        return version;
    }

    public boolean isDeleted() {
        return deleted;
    }
}
