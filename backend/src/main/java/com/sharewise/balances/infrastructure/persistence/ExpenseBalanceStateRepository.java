package com.sharewise.balances.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ExpenseBalanceStateRepository extends JpaRepository<ExpenseBalanceStateEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ExpenseBalanceStateEntity s where s.id = :id")
    Optional<ExpenseBalanceStateEntity> findByIdForUpdate(@Param("id") String id);
}
