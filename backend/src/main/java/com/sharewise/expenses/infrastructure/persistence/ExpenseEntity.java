package com.sharewise.expenses.infrastructure.persistence;

import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.expenses.domain.OriginalAmount;
import com.sharewise.expenses.domain.Payment;
import com.sharewise.expenses.domain.SplitMethod;
import com.sharewise.expenses.domain.SplitType;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database model of an expense. Kept apart from the domain class, so the domain stays plain Java.
 * The shares are not stored: they are recomputed from the split method when the expense is loaded.
 * The three "original" columns are filled only when the expense was entered in another currency
 * than the group's (they stay null otherwise, and for expenses recorded before this feature).
 */
@Entity
@Table(name = "expenses")
public class ExpenseEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "group_id", nullable = false, length = 36)
    private String groupId;

    @Column(nullable = false, length = 100)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "original_amount", precision = 19, scale = 2)
    private BigDecimal originalAmount;

    @Column(name = "original_currency", length = 3)
    private String originalCurrency;

    @Column(name = "exchange_rate", precision = 19, scale = 10)
    private BigDecimal exchangeRate;

    @Column(name = "expense_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "split_method", nullable = false, length = 20)
    private SplitType splitMethod;

    @Column(name = "expense_version", nullable = false)
    private long version;

    @Column(nullable = false)
    private boolean deleted;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "expense_payments", joinColumns = @JoinColumn(name = "expense_id"))
    @OrderColumn(name = "line_index")
    private List<PaymentLine> payments = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "expense_participants", joinColumns = @JoinColumn(name = "expense_id"))
    @OrderColumn(name = "line_index")
    private List<ParticipantLine> participants = new ArrayList<>();

    protected ExpenseEntity() {
        // for JPA
    }

    /** Copies the state of the domain object into this entity (new or already stored). */
    void updateFrom(Expense expense) {
        this.id = expense.getId().value();
        this.groupId = expense.getGroupId().value();
        this.description = expense.getDescription();
        this.amount = expense.getTotal().amount();
        this.currency = expense.getTotal().currency().getCurrencyCode();
        this.originalAmount = expense.getOriginal().map(o -> o.amount().amount()).orElse(null);
        this.originalCurrency = expense.getOriginal().map(o -> o.amount().currency().getCurrencyCode()).orElse(null);
        this.exchangeRate = expense.getOriginal().map(OriginalAmount::rate).orElse(null);
        this.date = expense.getDate();
        this.splitMethod = expense.getSplitMethod().type();
        this.version = expense.getVersion();
        this.deleted = expense.isDeleted();
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }

        payments.clear();
        expense.getPayments().forEach(p -> payments.add(new PaymentLine(p.payer().value(), p.amount().amount())));

        participants.clear();
        Map<MemberId, BigDecimal> values = expense.getSplitMethod().values();
        expense.getSplitMethod().participants()
                .forEach(member -> participants.add(new ParticipantLine(member.value(), values.get(member))));
    }

    static ExpenseEntity fromDomain(Expense expense) {
        ExpenseEntity entity = new ExpenseEntity();
        entity.updateFrom(expense);
        return entity;
    }

    Expense toDomain() {
        Currency cur = Currency.getInstance(currency);
        List<Payment> domainPayments = payments.stream()
                .map(line -> new Payment(MemberId.of(line.memberId), new Money(line.amount, cur)))
                .toList();

        List<MemberId> members = new ArrayList<>();
        Map<MemberId, BigDecimal> values = new LinkedHashMap<>();
        for (ParticipantLine line : participants) {
            MemberId member = MemberId.of(line.memberId);
            members.add(member);
            if (line.value != null) {
                values.put(member, line.value);
            }
        }

        OriginalAmount original = originalCurrency == null
                ? null
                : new OriginalAmount(new Money(originalAmount, Currency.getInstance(originalCurrency)), exchangeRate);

        return Expense.restore(ExpenseId.of(id), GroupId.of(groupId), description, new Money(amount, cur), date,
                domainPayments, SplitMethod.of(splitMethod, members, values), original, version, deleted);
    }

    @Embeddable
    public static class PaymentLine {

        @Column(name = "member_id", nullable = false, length = 36)
        private String memberId;

        @Column(nullable = false, precision = 19, scale = 2)
        private BigDecimal amount;

        protected PaymentLine() {
            // for JPA
        }

        PaymentLine(String memberId, BigDecimal amount) {
            this.memberId = memberId;
            this.amount = amount;
        }
    }

    @Embeddable
    public static class ParticipantLine {

        @Column(name = "member_id", nullable = false, length = 36)
        private String memberId;

        /** Exact amount, percentage or weight; null for an equal split. */
        @Column(name = "split_value", precision = 19, scale = 4)
        private BigDecimal value;

        protected ParticipantLine() {
            // for JPA
        }

        ParticipantLine(String memberId, BigDecimal value) {
            this.memberId = memberId;
            this.value = value;
        }
    }
}
