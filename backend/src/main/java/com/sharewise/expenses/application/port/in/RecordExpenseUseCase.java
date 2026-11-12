package com.sharewise.expenses.application.port.in;

import com.sharewise.expenses.domain.Expense;
import com.sharewise.shared.GroupId;

/** Input port: record a new expense in a group. Publishes ExpenseRecorded. */
public interface RecordExpenseUseCase {

    Expense recordExpense(GroupId groupId, ExpenseDetails details);
}
