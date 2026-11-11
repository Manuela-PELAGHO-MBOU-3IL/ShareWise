package com.sharewise.expenses.infrastructure.persistence;

import com.sharewise.expenses.application.port.out.ExpenseRepository;
import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.shared.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Adapter for the ExpenseRepository port, using Spring Data JPA. */
@Component
public class JpaExpenseRepository implements ExpenseRepository {

    private final ExpenseJpaRepository jpa;

    public JpaExpenseRepository(ExpenseJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Expense expense) {
        ExpenseEntity entity = jpa.findById(expense.getId().value())
                .orElseGet(() -> ExpenseEntity.fromDomain(expense));
        entity.updateFrom(expense);
        jpa.save(entity);
    }

    @Override
    public Optional<Expense> findById(ExpenseId id) {
        return jpa.findById(id.value()).map(ExpenseEntity::toDomain);
    }

    @Override
    public List<Expense> findActiveByGroup(GroupId groupId) {
        return jpa.findByGroupIdAndDeletedFalseOrderByDateDescCreatedAtDesc(groupId.value()).stream()
                .map(ExpenseEntity::toDomain)
                .toList();
    }
}
