package com.sharewise.expenses.application;

import com.sharewise.expenses.application.port.in.CorrectExpenseUseCase;
import com.sharewise.expenses.application.port.in.DeleteExpenseUseCase;
import com.sharewise.expenses.application.port.in.ExpenseDetails;
import com.sharewise.expenses.application.port.in.RecordExpenseUseCase;
import com.sharewise.expenses.application.port.out.CurrencyConversion;
import com.sharewise.expenses.application.port.out.ExpenseRepository;
import com.sharewise.expenses.application.port.out.GroupMembershipQuery;
import com.sharewise.expenses.domain.Amounts;
import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.expenses.domain.OriginalAmount;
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
    private final CurrencyConversion conversion;
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository expenses, GroupMembershipQuery groups, CurrencyConversion conversion,
                          ApplicationEventPublisher events) {
        this.expenses = expenses;
        this.groups = groups;
        this.conversion = conversion;
        this.events = events;
    }

    @Override
    @Transactional
    public Expense recordExpense(GroupId groupId, ExpenseDetails details) {
        Priced priced = price(requireGroup(groupId), details);
        SplitMethod split = toSplitMethod(details);

        Expense expense = Expense.record(groupId, details.description(), priced.total(), dateOf(details),
                priced.payments(), split, priced.original());
        requireMembers(expense);
        expenses.save(expense);

        events.publishEvent(new ExpenseRecorded(expense.getId(), groupId, expense.getVersion(), expense.netAmounts()));
        return expense;
    }

    @Override
    @Transactional
    public Expense correctExpense(ExpenseId expenseId, ExpenseDetails details) {
        Expense expense = getActiveExpense(expenseId);
        Priced priced = price(requireGroup(expense.getGroupId()), details);

        expense.correct(details.description(), priced.total(), dateOf(details), priced.payments(),
                toSplitMethod(details), priced.original());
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

    /** The amounts of an expense in the currency of the group, plus what was typed if it was another currency. */
    private record Priced(Money total, List<Payment> payments, OriginalAmount original) {
    }

    /**
     * An expense is always stored in the currency of its group, because balances and settlements
     * work in a single currency. If the user entered it in another currency, the total is converted
     * with the currency module and the original amount and the rate are kept for information.
     *
     * To avoid rounding differences between the total, the payments and the shares, a foreign-currency
     * expense has a single payer and cannot be split by exact amounts (percentages and weights
     * do not depend on the currency).
     */
    private Priced price(Currency groupCurrency, ExpenseDetails details) {
        Currency entered = details.currency() == null || details.currency().isBlank()
                ? groupCurrency
                : parseCurrency(details.currency());
        if (entered.equals(groupCurrency)) {
            return new Priced(Amounts.money(details.amount(), groupCurrency),
                    toPayments(details, groupCurrency), null);
        }

        String from = entered.getCurrencyCode();
        String to = groupCurrency.getCurrencyCode();
        if (details.payments() == null || details.payments().size() != 1) {
            throw new IllegalArgumentException("An expense in " + from + " needs a single payer. "
                    + "Enter it in " + to + " (the currency of the group) to have several payers.");
        }
        if (details.splitMethod() == SplitType.EXACT) {
            throw new IllegalArgumentException("An expense in " + from + " cannot be split by exact amounts. "
                    + "Enter it in " + to + " (the currency of the group) or choose another split.");
        }
        Money enteredTotal = Amounts.money(details.amount(), entered);
        Money enteredPayment = Amounts.money(details.payments().get(0).amount(), entered);
        if (!enteredPayment.equals(enteredTotal)) {
            throw new IllegalArgumentException(
                    "The payments add up to " + enteredPayment + " but the expense is " + enteredTotal);
        }

        CurrencyConversion.Converted converted = conversion.convert(enteredTotal, groupCurrency);
        if (!converted.result().isPositive()) {
            throw new IllegalArgumentException(enteredTotal + " is too small to be converted into " + to);
        }
        List<Payment> payments = List.of(new Payment(details.payments().get(0).memberId(), converted.result()));
        return new Priced(converted.result(), payments, new OriginalAmount(enteredTotal, converted.rate()));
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
