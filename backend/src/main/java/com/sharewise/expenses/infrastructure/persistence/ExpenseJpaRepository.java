package com.sharewise.expenses.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseJpaRepository extends JpaRepository<ExpenseEntity, String> {

    List<ExpenseEntity> findByGroupIdAndDeletedFalseOrderByDateDescCreatedAtDesc(String groupId);
}
