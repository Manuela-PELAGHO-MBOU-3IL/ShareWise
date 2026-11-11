package com.sharewise.expenses.infrastructure.groups;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroupEntity, String> {
}
