package com.sharewise.expenses.domain.event;

import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.util.Map;

/**
 * Published when an expense is recorded. Contract with the balances module.
 * netAmounts: + = the member is owed money, - = the member owes money. The sum is always 0.
 */
public record ExpenseRecorded(ExpenseId expenseId, GroupId groupId, long version,
                              Map<MemberId, Money> netAmounts) {

    public ExpenseRecorded {
        netAmounts = Map.copyOf(netAmounts);
    }
}
