package com.sharewise.balances.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ExpenseContributionRepository extends JpaRepository<ExpenseContributionEntity,Long> {
 List<ExpenseContributionEntity> findByGroupIdAndExpenseId(String groupId,String expenseId);
 void deleteByGroupIdAndExpenseId(String groupId,String expenseId);
}
