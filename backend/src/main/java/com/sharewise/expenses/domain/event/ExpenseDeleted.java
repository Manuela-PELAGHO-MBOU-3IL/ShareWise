package com.sharewise.expenses.domain.event;

import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;

/** Published when an expense is deleted. Balances cancels its entry with a reverse entry. */
public record ExpenseDeleted(ExpenseId expenseId, GroupId groupId, long version) {
}
