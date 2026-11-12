package com.sharewise.expenses.domain.event;

import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.util.Map;

/**
 * Published when an expense is corrected. netAmounts holds the new net amounts of the whole
 * expense (not a difference): Balances cancels the old entry and applies these instead.
 */
public record ExpenseCorrected(ExpenseId expenseId, GroupId groupId, long version,
                               Map<MemberId, Money> netAmounts) {

    public ExpenseCorrected {
        netAmounts = Map.copyOf(netAmounts);
    }
}
