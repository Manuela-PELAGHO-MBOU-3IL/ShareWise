package com.sharewise.expenses.application.port.out;

import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;

import java.util.List;
import java.util.Optional;

/** Output port: where expenses are stored. Implemented with JPA in infrastructure/persistence. */
public interface ExpenseRepository {

    void save(Expense expense);

    Optional<Expense> findById(ExpenseId id);

    /** Expenses of a group that are not deleted, most recent first. */
    List<Expense> findActiveByGroup(GroupId groupId);
}
