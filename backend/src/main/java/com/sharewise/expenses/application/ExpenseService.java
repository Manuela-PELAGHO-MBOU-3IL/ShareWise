package com.sharewise.expenses.application;

import com.sharewise.expenses.application.port.in.CorrectExpenseUseCase;
import com.sharewise.expenses.application.port.in.DeleteExpenseUseCase;
import com.sharewise.expenses.application.port.in.ExpenseDetails;
import com.sharewise.expenses.application.port.in.RecordExpenseUseCase;
import com.sharewise.expenses.application.port.out.ExpenseRepository;
import com.sharewise.expenses.application.port.out.GroupMembershipQuery;
import com.sharewise.expenses.domain.Amounts;
import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.expenses.domain.Payment;
import com.sharewise.expenses.domain.Share;
import com.sharewise.expenses.domain.SplitMethod;
import com.sharewise.expenses.domain.SplitType;
import com.sharewise.expenses.domain.event.ExpenseCorrected;
import com.sharewise.expenses.domain.event.ExpenseDeleted;
import com.sharewise.expenses.domain.event.ExpenseRecorded;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Application service of the expenses module.
 * Each use case follows the same steps: check the group, call the domain, save, publish an event.
 * The events are published inside the transaction, so Balances is updated in the same transaction.
 */
@Service
public class ExpenseService implements RecordExpenseUseCase, CorrectExpenseUseCase, DeleteExpenseUseCase {

    private final ExpenseRepository expenses;
    private final GroupMembershipQuery groups;
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository expenses, GroupMembershipQuery groups, ApplicationEventPublisher events) {
        this.expenses = expenses;
        this.groups = groups;
        this.events = events;
    }

    @Override
    @Transactional
    public Expense recordExpense(GroupId groupId, ExpenseDetails details) {
        Currency currency = currencyFor(groupId, details.currency());
        Money total = Amounts.money(details.amount(), currency);
        List<Payment> payments = toPayments(details, currency);
        SplitMethod split = toSplitMethod(details);

        Expense expense = Expense.record(groupId, details.description(), total, dateOf(details), payments, split);
        requireMembers(expense);
        expenses.save(expense);

        events.publishEvent(new ExpenseRecorded(expense.getId(), groupId, expense.getVersion(), expense.netAmounts()));
        return expense;
    }

    @Override
    @Transactional
    public Expense correctExpense(ExpenseId expenseId, ExpenseDetails details) {
        Expense expense = getActiveExpense(expenseId);
        Currency currency = currencyFor(expense.getGroupId(), details.currency());

        expense.correct(details.description(), Amounts.money(details.amount(), currency), dateOf(details),
                toPayments(details, currency), toSplitMethod(details));
        requireMembers(expense);
        expenses.save(expense);

        events.publishEvent(new ExpenseCorrected(expense.getId(), expense.getGroupId(), expense.getVersion(),
                expense.netAmounts()));
        return expense;
    }

    @Override
    @Transactional
    public void deleteExpense(ExpenseId expenseId) {
        Expense expense = getActiveExpense(expenseId);
        expense.delete();
        expenses.save(expense);

        events.publishEvent(new ExpenseDeleted(expense.getId(), expense.getGroupId(), expense.getVersion()));
    }

    @Transactional(readOnly = true)
    public Expense getActiveExpense(ExpenseId expenseId) {
        return expenses.findById(expenseId)
                .filter(expense -> !expense.isDeleted())
                .orElseThrow(() -> new ExpenseNotFoundException(expenseId));
    }

    @Transactional(readOnly = true)
    public List<Expense> listExpenses(GroupId groupId) {
        requireGroup(groupId);
        return expenses.findActiveByGroup(groupId);
    }

    /**
     * Computes the shares without saving anything, so the form can show them before the user confirms.
     * The frontend never computes the shares itself.
     */
    public List<Share> previewSplit(BigDecimal amount, String currencyCode, SplitType method,
                                    List<ExpenseDetails.ParticipantLine> participants) {
        Money total = Amounts.money(amount, parseCurrency(currencyCode));
        if (!total.isPositive()) {
            throw new IllegalArgumentException("The amount of an expense must be positive");
        }
        return toSplitMethod(method, participants).computeShares(total);
    }

    // ----- Helpers -----

    private Currency requireGroup(GroupId groupId) {
        return groups.groupCurrency(groupId).orElseThrow(() -> new ExpenseNotFoundException(groupId));
    }

    // For now an expense is always in the currency of its group; foreign currencies
    // come with the currency module (ExchangeRateProvider) in step 3 of the plan.
    private Currency currencyFor(GroupId groupId, String requestedCurrency) {
        Currency groupCurrency = requireGroup(groupId);
        if (requestedCurrency != null && !requestedCurrency.isBlank()
                && !parseCurrency(requestedCurrency).equals(groupCurrency)) {
            throw new IllegalArgumentException("Expenses must be in the currency of the group ("
                    + groupCurrency.getCurrencyCode() + ")");
        }
        return groupCurrency;
    }

    private void requireMembers(Expense expense) {
        for (MemberId member : expense.involvedMembers()) {
            if (!groups.isMember(expense.getGroupId(), member)) {
                throw new IllegalArgumentException("Member " + member.value() + " is not a member of this group");
            }
        }
    }

    private static LocalDate dateOf(ExpenseDetails details) {
        return details.date() != null ? details.date() : LocalDate.now();
    }

    private static List<Payment> toPayments(ExpenseDetails details, Currency currency) {
        if (details.payments() == null) {
            return List.of();
        }
        List<Payment> payments = new ArrayList<>();
        for (ExpenseDetails.PaymentLine line : details.payments()) {
            payments.add(new Payment(line.memberId(), Amounts.money(line.amount(), currency)));
        }
        return payments;
    }

    private static SplitMethod toSplitMethod(ExpenseDetails details) {
        return toSplitMethod(details.splitMethod(), details.participants());
    }

    private static SplitMethod toSplitMethod(SplitType method, List<ExpenseDetails.ParticipantLine> lines) {
        if (method == null) {
            throw new IllegalArgumentException("A split method is required");
        }
        if (lines == null) {
            lines = List.of();
        }
        List<MemberId> participants = new ArrayList<>();
        Map<MemberId, BigDecimal> values = new LinkedHashMap<>();
        for (ExpenseDetails.ParticipantLine line : lines) {
            participants.add(line.memberId());
            if (method != SplitType.EQUAL && values.put(line.memberId(), line.value()) != null) {
                throw new IllegalArgumentException("A participant appears twice");
            }
        }
        return SplitMethod.of(method, participants, values);
    }

    private static Currency parseCurrency(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Currency must not be blank");
        }
        try {
            return Currency.getInstance(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown currency: " + code);
        }
    }
}
