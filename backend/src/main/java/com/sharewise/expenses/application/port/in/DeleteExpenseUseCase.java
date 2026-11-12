package com.sharewise.expenses.application.port.in;

import com.sharewise.expenses.domain.ExpenseId;

/** Input port: delete an expense. Publishes ExpenseDeleted. */
public interface DeleteExpenseUseCase {

    void deleteExpense(ExpenseId expenseId);
}
