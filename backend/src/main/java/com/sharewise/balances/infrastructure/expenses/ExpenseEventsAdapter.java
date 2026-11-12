package com.sharewise.balances.infrastructure.expenses;

import com.sharewise.balances.application.ExpenseEventHandler;
import com.sharewise.expenses.domain.event.ExpenseCorrected;
import com.sharewise.expenses.domain.event.ExpenseDeleted;
import com.sharewise.expenses.domain.event.ExpenseRecorded;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adapter that feeds the events of the expenses module into the balances ledger.
 * It only translates the contract types (ExpenseId, GroupId, MemberId, Money) to the plain values
 * used by ExpenseEventHandler. The listeners are synchronous: the balances are updated in the
 * same transaction as the expense, so an invalid expense never leaves the balances half updated.
 */
@Component
public class ExpenseEventsAdapter {

    private final ExpenseEventHandler handler;

    public ExpenseEventsAdapter(ExpenseEventHandler handler) {
        this.handler = handler;
    }

    @EventListener
    public void on(ExpenseRecorded event) {
        handler.expenseRecorded(event.groupId().value(), event.expenseId().value(), event.version(),
                toAmounts(event.netAmounts()));
    }

    @EventListener
    public void on(ExpenseCorrected event) {
        handler.expenseCorrected(event.groupId().value(), event.expenseId().value(), event.version(),
                toAmounts(event.netAmounts()));
    }

    @EventListener
    public void on(ExpenseDeleted event) {
        handler.expenseDeleted(event.groupId().value(), event.expenseId().value(), event.version());
    }

    private static Map<String, BigDecimal> toAmounts(Map<MemberId, Money> netAmounts) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        netAmounts.forEach((member, money) -> amounts.put(member.value(), money.amount()));
        return amounts;
    }
}
