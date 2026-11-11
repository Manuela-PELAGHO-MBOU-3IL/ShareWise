package com.sharewise.expenses.application.port.in;

import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;

/** Input port: correct an existing expense. Publishes ExpenseCorrected. */
public interface CorrectExpenseUseCase {

    Expense correctExpense(ExpenseId expenseId, ExpenseDetails details);
}
