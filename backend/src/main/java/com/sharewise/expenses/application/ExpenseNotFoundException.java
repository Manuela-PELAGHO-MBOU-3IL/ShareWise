package com.sharewise.expenses.application;

import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;

public class ExpenseNotFoundException extends RuntimeException {

    public ExpenseNotFoundException(ExpenseId expenseId) {
        super("Expense not found: " + expenseId.value());
    }

    public ExpenseNotFoundException(GroupId groupId) {
        super("Group not found: " + groupId.value());
    }
}
